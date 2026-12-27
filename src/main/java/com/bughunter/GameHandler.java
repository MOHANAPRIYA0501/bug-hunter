package com.bughunter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class GameHandler extends TextWebSocketHandler {
    private static class Player {
        final WebSocketSession socket; // null for the bot
        int hp = 100;
        boolean answered;
        Match match;
        Player(WebSocketSession socket) { this.socket = socket; }
    }

    private static class Match {
        final Player[] players;
        final List<Question> deck;
        int round = -1;
        long started;
        boolean open, over;
        Match(Player a, Player b, String lang) {
            players = new Player[] {a, b};
            deck = new ArrayList<>(Question.DECKS.get(lang));
            Collections.shuffle(deck);
        }
        Question question() { return deck.get(round % deck.size()); }
        Player other(Player p) { return players[0] == p ? players[1] : players[0]; }
    }

    private static class Solo {
        final Player player;
        final List<Question> deck;
        int lives = 3, score, round, zaps = 1;
        boolean open = true;
        Solo(Player player, String lang) {
            this.player = player;
            deck = new ArrayList<>(Question.DECKS.get(lang));
            Collections.shuffle(deck);
        }
        Question question() { return deck.get(round % deck.size()); }
    }

    private final Map<String, Solo> solos = new HashMap<>();
    private final Map<String, Player> players = new HashMap<>();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private final ObjectMapper json = new ObjectMapper();
    private final Random random = new Random();
    private final Map<String, Player> waiting = new HashMap<>(); // one per language

    @Override
    protected synchronized void handleTextMessage(WebSocketSession s, TextMessage message) throws Exception {
        var data = json.readTree(message.getPayload());
        Player p = players.get(s.getId());
        switch (data.path("type").asText()) {
            case "join" -> {
                solos.remove(s.getId());
                if (p != null && p.match != null && !p.match.over) return;
                String lang = data.path("lang").asText();
                if (!Question.DECKS.containsKey(lang)) return;
                waiting.values().removeIf(w -> w.socket == s);
                p = new Player(s);
                players.put(s.getId(), p);
                if (data.path("bot").asBoolean()) {
                    start(p, new Player(null), lang);
                } else if (!waiting.containsKey(lang)) {
                    waiting.put(lang, p);
                    send(p, Map.of("type", "wait"));
                } else {
                    start(waiting.remove(lang), p, lang);
                }
            }
            case "survival" -> {
                String lang = data.path("lang").asText();
                if (!Question.DECKS.containsKey(lang)) return;
                waiting.values().removeIf(w -> w.socket == s);
                Solo solo = new Solo(new Player(s), lang);
                solos.put(s.getId(), solo);
                soloRound(solo);
            }
            case "zap" -> {
                Solo solo = solos.get(s.getId());
                if (solo == null || !solo.open || solo.zaps == 0) return;
                List<Integer> safe = new ArrayList<>();
                for (int i = 0; i < solo.question().lines().size(); i++) {
                    if (i != solo.question().bug()) safe.add(i);
                }
                Collections.shuffle(safe);
                solo.zaps--;
                // always leave the bug and at least one safe line
                send(solo.player, Map.of("type", "zapped", "lines", safe.subList(0, safe.size() / 2), "zaps", solo.zaps));
            }
            case "answer" -> {
                Solo solo = solos.get(s.getId());
                if (solo != null) {
                    if (solo.open) soloResult(solo, data.path("line").asInt(-1));
                    return;
                }
                if (p != null && p.match != null) answer(p, data.path("line").asInt(-1));
            }
            default -> { }
        }
    }

    @Override
    public synchronized void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
        solos.remove(s.getId());
        Player p = players.remove(s.getId());
        if (p == null) return;
        waiting.values().remove(p);
        if (p.match != null && !p.match.over) {
            p.match.over = true;
            send(p.match.other(p), Map.of("type", "over", "won", true));
        }
    }

    // The timer shrinks by 2 seconds per bug found, down to 10
    private synchronized void soloRound(Solo solo) {
        if (solos.get(solo.player.socket.getId()) != solo) return;
        solo.open = true;
        int round = solo.round;
        int seconds = Math.max(10, 30 - 2 * solo.score);
        send(solo.player, Map.of("type", "solo", "lines", solo.question().lines(),
            "lives", solo.lives, "score", solo.score, "seconds", seconds, "zaps", solo.zaps));
        timer.schedule(() -> soloTimeout(solo, round), seconds, TimeUnit.SECONDS);
    }

    private synchronized void soloTimeout(Solo solo, int round) {
        if (solo.open && solo.round == round && solos.get(solo.player.socket.getId()) == solo) soloResult(solo, -1);
    }

    private void soloResult(Solo solo, int line) {
        solo.open = false;
        Question q = solo.question();
        if (line == q.bug()) {
            solo.score++;
            if (solo.score % 3 == 0) solo.zaps++;
        } else {
            solo.lives--;
        }
        solo.round++;
        boolean over = solo.lives == 0 || solo.round == solo.deck.size(); // never repeat
        send(solo.player, Map.of("type", "soloReveal", "bug", q.bug(), "why", q.why(),
            "lives", solo.lives, "score", solo.score, "over", over));
        if (over) solos.remove(solo.player.socket.getId());
        else timer.schedule(() -> soloRound(solo), 4, TimeUnit.SECONDS);
    }

    private void start(Player a, Player b, String lang) {
        Match m = new Match(a, b, lang);
        a.match = m;
        b.match = m;
        next(m);
    }

    private synchronized void next(Match m) {
        if (m.over) return;
        m.round++;
        m.open = true;
        m.started = System.currentTimeMillis();
        for (Player p : m.players) {
            p.answered = false;
            send(p, Map.of("type", "round", "lines", m.question().lines(),
                "you", p.hp, "them", m.other(p).hp));
        }
        int round = m.round;
        timer.schedule(() -> timeout(m, round), 30, TimeUnit.SECONDS);
        for (Player p : m.players) {
            if (p.socket == null) timer.schedule(() -> bot(m, p, round), 7 + random.nextInt(8), TimeUnit.SECONDS);
        }
    }

    private synchronized void timeout(Match m, int round) {
        if (m.open && m.round == round) finish(m, "Time is up.");
    }

    private synchronized void bot(Match m, Player bot, int round) {
        if (!m.open || m.round != round) return;
        int right = m.question().bug();
        answer(bot, random.nextInt(100) < 65 ? right : (right + 1) % m.question().lines().size());
    }

    private void answer(Player p, int line) {
        Match m = p.match;
        if (m.over || !m.open || p.answered) return;
        p.answered = true;
        Player rival = m.other(p);
        if (line == m.question().bug()) {
            long seconds = (System.currentTimeMillis() - m.started) / 1000;
            int damage = (int) Math.max(15, 35 - seconds);
            rival.hp = Math.max(0, rival.hp - damage);
            send(p, Map.of("type", "hit", "target", "them", "damage", damage));
            send(rival, Map.of("type", "hit", "target", "you", "damage", damage));
            finish(m, "");
        } else {
            p.hp = Math.max(0, p.hp - 10);
            send(p, Map.of("type", "hit", "target", "you", "damage", 10));
            send(rival, Map.of("type", "hit", "target", "them", "damage", 10));
            if (p.hp == 0 || rival.answered) finish(m, "");
        }
    }

    private void finish(Match m, String note) {
        m.open = false;
        for (Player p : m.players) {
            send(p, Map.of("type", "reveal", "bug", m.question().bug(),
                "why", (note + " " + m.question().why()).trim(), "you", p.hp, "them", m.other(p).hp));
        }
        if (m.players[0].hp == 0 || m.players[1].hp == 0) {
            m.over = true;
            for (Player p : m.players) send(p, Map.of("type", "over", "won", p.hp > 0));
        } else {
            timer.schedule(() -> next(m), 4, TimeUnit.SECONDS);
        }
    }

    private void send(Player p, Map<String, Object> data) {
        if (p.socket == null || !p.socket.isOpen()) return;
        try {
            p.socket.sendMessage(new TextMessage(json.writeValueAsString(data)));
        } catch (Exception e) {
            System.err.println("Send failed: " + e.getMessage());
        }
    }
}