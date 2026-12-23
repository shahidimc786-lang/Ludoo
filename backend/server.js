const express = require("express");
const http = require("http");
const cors = require("cors");
const crypto = require("crypto");
const { Server } = require("socket.io");

const app = express();
app.use(cors());
app.use(express.json());

const server = http.createServer(app);
const io = new Server(server, { cors: { origin: "*" } });

// Authoritative in-memory match registry (sync/persist to Firestore or PostgreSQL in production)
const rooms = new Map();
const auditLogs = [];

function fairDie() {
  return crypto.randomInt(1, 7);
}

function generateRoomCode() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let code = "";
  for (let i = 0; i < 6; i++) code += chars[crypto.randomInt(0, chars.length)];
  return code;
}

// Verify admin token header in production (replace stub check with Firebase Admin verifyIdToken)
function requireAdmin(req, res, next) {
  const expectedSecret = process.env.ADMIN_API_TOKEN;
  const authHeader = req.headers.authorization || "";
  if (!expectedSecret || authHeader !== `Bearer ${expectedSecret}`) {
    return res.status(401).json({ error: "Admin authentication required." });
  }
  next();
}

app.get("/health", (_req, res) => {
  res.json({ ok: true, activeRooms: rooms.size, time: new Date().toISOString() });
});

app.get("/api/admin/rooms", requireAdmin, (_req, res) => {
  res.json(Array.from(rooms.values()));
});

app.get("/api/admin/audit-logs", requireAdmin, (_req, res) => {
  res.json(auditLogs.slice(-100).reverse());
});

app.post("/api/admin/rooms/:code/custom-dice", requireAdmin, (req, res) => {
  const room = rooms.get(req.params.code.toUpperCase());
  if (!room) return res.status(404).json({ error: "Room not found." });
  if (room.visibility !== "PRIVATE") {
    return res.status(403).json({ error: "Custom dice mode is strictly prohibited in PUBLIC matchmaking rooms." });
  }
  const { enabled, forcedNextDice } = req.body;
  if (typeof enabled === "boolean") room.customDiceEnabled = enabled;
  if (typeof forcedNextDice === "number" && forcedNextDice >= 0 && forcedNextDice <= 6) {
    room.forcedNextDice = room.customDiceEnabled ? forcedNextDice : 0;
  }
  const entry = {
    action: "UPDATE_CUSTOM_DICE",
    roomCode: room.roomCode,
    customDiceEnabled: room.customDiceEnabled,
    forcedNextDice: room.forcedNextDice,
    timestamp: new Date().toISOString(),
  };
  auditLogs.push(entry);
  io.to(room.roomCode).emit("custom_mode_status", {
    roomCode: room.roomCode,
    customDiceEnabled: room.customDiceEnabled,
  });
  res.json({ room, audit: entry });
});

io.on("connection", (socket) => {
  socket.on("create_room", ({ visibility = "PRIVATE", mode = "ONE_VS_ONE", playerName = "Host", uid }) => {
    const roomCode = generateRoomCode();
    const room = {
      roomCode,
      hostUid: uid || socket.id,
      visibility: visibility === "PUBLIC" ? "PUBLIC" : "PRIVATE",
      mode,
      status: "WAITING",
      maxPlayers: mode === "ONE_VS_ONE" ? 2 : 4,
      players: [{ uid: uid || socket.id, socketId: socket.id, name: playerName, color: "RED", team: 0, connected: true }],
      currentTurnSlot: 0,
      turnPhase: "ROLL",
      diceValue: 0,
      recentRolls: [],
      tokenPositions: Array(16).fill(-1),
      customDiceEnabled: false,
      forcedNextDice: 0,
    };
    rooms.set(roomCode, room);
    socket.join(roomCode);
    socket.emit("room_updated", sanitizeForPlayers(room));
  });

  socket.on("join_room", ({ roomCode, playerName = "Player", uid }) => {
    const room = rooms.get(String(roomCode || "").toUpperCase());
    if (!room) return socket.emit("room_error", "Room not found.");
    const existing = room.players.find((p) => p.uid === uid);
    if (existing) {
      existing.socketId = socket.id;
      existing.connected = true;
      socket.join(room.roomCode);
      return io.to(room.roomCode).emit("room_updated", sanitizeForPlayers(room));
    }
    if (room.players.length >= room.maxPlayers) return socket.emit("room_error", "Room is full.");
    const colors = room.mode === "ONE_VS_ONE" ? ["RED", "YELLOW"] : ["RED", "GREEN", "YELLOW", "BLUE"];
    const idx = room.players.length;
    const team = room.mode === "TWO_VS_TWO" ? idx % 2 : idx;
    room.players.push({ uid: uid || socket.id, socketId: socket.id, name: playerName, color: colors[idx], team, connected: true });
    if (room.players.length === room.maxPlayers) room.status = "PLAYING";
    socket.join(room.roomCode);
    io.to(room.roomCode).emit("room_updated", sanitizeForPlayers(room));
  });

  socket.on("roll_dice", ({ roomCode, uid }) => {
    const room = rooms.get(String(roomCode || "").toUpperCase());
    if (!room || room.status !== "PLAYING" || room.turnPhase !== "ROLL") return;
    const active = room.players[room.currentTurnSlot];
    if (!active || active.uid !== uid) return;

    // Fair CSPRNG in public rooms; disclosed forced die only in private custom rooms
    let rolled = fairDie();
    if (room.visibility === "PRIVATE" && room.customDiceEnabled && room.forcedNextDice >= 1 && room.forcedNextDice <= 6) {
      rolled = room.forcedNextDice;
      room.forcedNextDice = 0;
    }
    room.diceValue = rolled;
    room.recentRolls = [rolled, ...room.recentRolls].slice(0, 12);
    room.turnPhase = "MOVE";
    io.to(room.roomCode).emit("room_updated", sanitizeForPlayers(room));
  });

  socket.on("disconnect", () => {
    for (const room of rooms.values()) {
      const p = room.players.find((pl) => pl.socketId === socket.id);
      if (p) {
        p.connected = false;
        io.to(room.roomCode).emit("room_updated", sanitizeForPlayers(room));
      }
    }
  });
});

function sanitizeForPlayers(room) {
  const { forcedNextDice, ...publicView } = room;
  return publicView;
}

const PORT = process.env.PORT || 3000;
server.listen(PORT, () => console.log(`Ludo Crown Socket.IO server listening on :${PORT}`));
