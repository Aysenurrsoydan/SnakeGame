import java.util.*;
import java.io.*;

public class SnakeGame {

    // ==================== CONSTANTS ====================
    static final int WIDTH = 75;              // Grid width (x axis)
    static final int HEIGHT = 10;             // Grid height (y axis)
    static final int SNAKE_COUNT = 2;         // Number of snakes in the game
    static final long TIMEOUT_MS = 10_000;    // Timeout in milliseconds (10 seconds)
    static final int MAX_SPEED = 5;           // Maximum speed value (1 = fastest)
    static final long TICK_MS = 100;          // Duration of one tick in ms
    static int[][] scoreMap = new int[WIDTH][HEIGHT]; // Score value for each cell

    // ==================== LOG ====================
    static PrintWriter logWriter;             // Writer for log.txt

    static void log(String message) {
        if (logWriter != null) {
            logWriter.println(message);
            logWriter.flush();
        }
    }

    // ==================== GLOBAL STATE ====================
    static int[] food = new int[2];           // Food coordinates {x, y}
    static int[][] occupancy = new int[WIDTH][HEIGHT]; // -1 = empty, >=0 = snake id
    static List<Snake> snakes = new ArrayList<>(); // All snakes (ArrayList stays)
    static Random rnd = new Random();         // Random generator
    static long startTime;                    // Time when the current round started
    static boolean gameOver = false;          // True when the game has ended

    // ==================== MAIN ====================
    public static void main(String[] args) {
        try {
            File logFile = new File("log.txt");
            if (logFile.exists()) {
                logFile.delete();
            }
            logWriter = new PrintWriter(new FileWriter("log.txt"));
        } catch (IOException e) {
            System.out.println("Could not open log.txt: " + e.getMessage());
        }

        log("=== GAME STARTED === " + new Date());

        initialize();

        Thread quitThread = new Thread(() -> {
            try {
                while (!gameOver) {
                    if (System.in.available() > 0) {
                        int c = System.in.read();
                        if (c == 'q' || c == 'Q') {
                            gameOver = true;
                            log("User quit.");
                            logWriter.close();
                            System.exit(0);
                        }
                    }
                    Thread.sleep(100);
                }
            } catch (Exception ignored) {}
        });
        quitThread.setDaemon(true);
        quitThread.start();

        log("[STARTING] Game loop is starting...");

        // ========== MAIN GAME LOOP ==========
        while (!gameOver) {
            long elapsed = System.currentTimeMillis() - startTime;

            // Check timeout (10 seconds real time)
            if (elapsed >= TIMEOUT_MS) {
                gameOver = true;
                log("TIMEOUT! Food was not eaten within 10 seconds. Game over.");
                break;
            }

            // Ask each alive snake whether it moves this tick and compute its next move
            for (Snake s : snakes) {
                if (!s.alive) {
                    s.willMoveThisTick = false;
                    continue;
                }

                if (s.waitCounter == 0) {
                    s.willMoveThisTick = true;
                    s.waitCounter = s.speed - 1;
                } else {
                    s.willMoveThisTick = false;
                    s.waitCounter--;
                    continue;
                }

                int[] nextStep = bfsNextStep(s);
                log("[BFS] Snake " + s.id + " result: " + (nextStep != null ? "(" + nextStep[0] + "," + nextStep[1] + ")" : "null"));
                if (nextStep != null) {
                    s.direction = nextStep;
                } else {
                    // BFS could not find a path -> snake dies
                    s.alive = false;
                    s.willMoveThisTick = false;
                    removeFromGrid(s);
                    log("[COLLISION/DEAD] Snake " + s.id + " died (no path to food).");
                }
            }

            moveAll();
            draw(elapsed);

            // Check if all snakes are dead
            boolean allDead = true;
            for (Snake s : snakes) {
                if (s.alive) {
                    allDead = false;
                    break;
                }
            }
            if (allDead) {
                gameOver = true;
                log("ALL SNAKES ARE DEAD! Game over.");
                break;
            }

            try { Thread.sleep(TICK_MS); } catch (InterruptedException ignored) {}
        }

        printResults();
        log("=== GAME ENDED === " + new Date());
        logWriter.close();
    }

    // ==================== INITIALIZATION ====================
    static void initialize() {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                occupancy[x][y] = -1;
            }
        }

        char[] characters = {'#', '*', '-'};
        snakes.clear();

        for (int i = 0; i < SNAKE_COUNT; i++) {
            int x, y;
            do {
                x = rnd.nextInt(WIDTH);
                y = rnd.nextInt(HEIGHT);
            } while (occupancy[x][y] != -1);

            int speed = rnd.nextInt(MAX_SPEED) + 1;
            Snake s = new Snake(i, x, y, speed);
            s.character = characters[rnd.nextInt(characters.length)];
            snakes.add(s);
            occupancy[x][y] = i;
        }

        generateFood();
        updateScores();
        startTime = System.currentTimeMillis();

        // Log the initial state
        log("=== INITIAL STATE ===");
        log("Grid: " + WIDTH + "x" + HEIGHT);
        log("Food: (" + food[0] + "," + food[1] + ")");
        for (Snake s : snakes) {
            log("Snake " + s.id + " | head: (" + s.head()[0] + "," + s.head()[1]
                + ") | speed: " + s.speed + " | character: " + s.character);
        }
        log("=====================");
    }

    // ==================== FOOD GENERATION ====================
    static void generateFood() {
        for (int attempt = 0; attempt < 30; attempt++) {
            int x = rnd.nextInt(WIDTH);
            int y = rnd.nextInt(HEIGHT);
            if (occupancy[x][y] == -1) {
                food[0] = x;
                food[1] = y;
                return;
            }
        }
    }

    // ==================== SCORE MAP ====================
    static void updateScores() {
        int maxDistance = (WIDTH - 1) + (HEIGHT - 1);

        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (occupancy[x][y] != -1 || (x == food[0] && y == food[1])) {
                    scoreMap[x][y] = 0;
                } else {
                    int distance = Math.abs(x - food[0]) + Math.abs(y - food[1]);
                    scoreMap[x][y] = (int) Math.round(100.0 * (maxDistance - distance) / maxDistance);
                }
            }
        }
    }

    // ==================== BFS ====================
    static int[] bfsNextStep(Snake snake) {
        int[] head = snake.head();
        if (head == null) return null;

        int bx = head[0], by = head[1];
        if (bx == food[0] && by == food[1]) {
            return null;
        }

        boolean[][] visited = new boolean[WIDTH][HEIGHT];
        int[][][] parent = new int[WIDTH][HEIGHT][2];
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                parent[x][y][0] = -1;
                parent[x][y][1] = -1;
            }
        }

        MyQueue queue = new MyQueue();
        queue.enqueue(new int[]{bx, by});
        visited[bx][by] = true;

        int[][] directions = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        boolean found = false;

        while (!queue.isEmpty()) {
            int[] current = queue.dequeue();
            int cx = current[0];
            int cy = current[1];

            if (cx == food[0] && cy == food[1]) {
                found = true;
                break;
            }

            for (int[] dir : directions) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];

                if (nx >= 0 && nx < WIDTH && ny >= 0 && ny < HEIGHT && !visited[nx][ny]) {
                    visited[nx][ny] = true;
                    parent[nx][ny][0] = cx;
                    parent[nx][ny][1] = cy;
                    queue.enqueue(new int[]{nx, ny});
                }
            }
        }

        if (!found) {
            return null;
        }

        int[] previous = new int[]{food[0], food[1]};
        while (parent[previous[0]][previous[1]][0] != bx || parent[previous[0]][previous[1]][1] != by) {
            int px = parent[previous[0]][previous[1]][0];
            int py = parent[previous[0]][previous[1]][1];
            previous[0] = px;
            previous[1] = py;
        }

        int dirX = previous[0] - bx;
        int dirY = previous[1] - by;
        return new int[]{dirX, dirY};
    }

    // ==================== MOVEMENT ====================
    static void moveAll() {
        // Step 1: compute new head positions
        int[][] newHeads = new int[snakes.size()][];
        boolean[] willDie = new boolean[snakes.size()];

        for (int i = 0; i < snakes.size(); i++) {
            Snake s = snakes.get(i);
            if (s.alive && s.willMoveThisTick) {
                int[] head = s.head();
                int nx = head[0] + s.direction[0];
                int ny = head[1] + s.direction[1];

                if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) {
                    willDie[i] = true;
                    log("[COLLISION] Snake " + s.id + " hit the wall.");
                } else {
                    newHeads[i] = new int[]{nx, ny};
                }
            }
        }

        // Step 2a: other-snake collision check
        for (int i = 0; i < snakes.size(); i++) {
            if (newHeads[i] != null && !willDie[i]) {
                Snake s = snakes.get(i);
                int nx = newHeads[i][0];
                int ny = newHeads[i][1];
                int targetOwner = occupancy[nx][ny];

                if (targetOwner != -1 && targetOwner != s.id) {
                    willDie[i] = true;
                    for (int j = 0; j < snakes.size(); j++) {
                        if (snakes.get(j).id == targetOwner && snakes.get(j).alive) {
                            willDie[j] = true;
                            log("[COLLISION] Snake " + s.id + " collided with Snake " + targetOwner + " at (" + nx + "," + ny + "). Both die.");
                            break;
                        }
                    }
                }
            }
        }

        // Step 2b: two snakes targeting the same cell -> both die
        for (int i = 0; i < snakes.size(); i++) {
            if (newHeads[i] == null) continue;
            for (int j = i + 1; j < snakes.size(); j++) {
                if (newHeads[j] == null) continue;
                if (newHeads[i][0] == newHeads[j][0] && newHeads[i][1] == newHeads[j][1]) {
                    willDie[i] = true;
                    willDie[j] = true;
                    log("[COLLISION] Snake " + snakes.get(i).id + " and Snake " + snakes.get(j).id
                        + " targeted the same cell (" + newHeads[i][0] + "," + newHeads[i][1] + "). Both die.");
                }
            }
        }

        // Step 3: remove dead snakes from the grid
        for (int i = 0; i < snakes.size(); i++) {
            if (willDie[i]) {
                Snake s = snakes.get(i);
                if (s.alive) {
                    s.alive = false;
                    removeFromGrid(s);
                }
            }
        }

        // Step 4: move alive snakes
        boolean foodEaten = false;
        Snake eaterSnake = null;

        for (int i = 0; i < snakes.size(); i++) {
            Snake s = snakes.get(i);
            if (!s.alive || newHeads[i] == null) {
                continue;
            }

            int nx = newHeads[i][0];
            int ny = newHeads[i][1];

            s.body.addFirst(new int[]{nx, ny});
            s.score += scoreMap[nx][ny];

            if (nx == food[0] && ny == food[1]) {
                foodEaten = true;
                eaterSnake = s;
                s.score += 2000;
            } else {
                int[] removedTail = s.body.removeLast();
                if (removedTail != null) {
                    boolean stillOccupiedBySelf = false;
                    for (int k = 0; k < s.body.size(); k++) {
                        int[] seg = s.body.get(k);
                        if (seg[0] == removedTail[0] && seg[1] == removedTail[1]) {
                            stillOccupiedBySelf = true;
                            break;
                        }
                    }
                    if (!stillOccupiedBySelf && occupancy[removedTail[0]][removedTail[1]] == s.id) {
                        occupancy[removedTail[0]][removedTail[1]] = -1;
                    }
                }
            }

            occupancy[nx][ny] = s.id;
        }

        // Step 5: if food was eaten, spawn new food and reset the timer
        if (foodEaten) {
            log("[FOOD EATEN] Snake " + (eaterSnake != null ? eaterSnake.id : -1)
                + " ate the food. Score: " + (eaterSnake != null ? eaterSnake.score : -1));
            generateFood();
            updateScores();
            startTime = System.currentTimeMillis();
        }
    }

    // ==================== REMOVE FROM GRID ====================
    static void removeFromGrid(Snake s) {
        for (int i = 0; i < s.body.size(); i++) {
            int[] cell = s.body.get(i);
            if (occupancy[cell[0]][cell[1]] == s.id) {
                occupancy[cell[0]][cell[1]] = -1;
            }
        }
    }

    // ==================== DRAW ====================
    static void draw(long elapsedMs) {
        // Step 1: clear the console
        try {
            if (System.getProperty("os.name").contains("Windows")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                new ProcessBuilder("clear").inheritIO().start().waitFor();
            }
        } catch (Exception e) {
            // silently ignore
        }

        StringBuilder sb = new StringBuilder();

        // Step 2: header
        long remaining = Math.max(0, TIMEOUT_MS - elapsedMs);
        sb.append("=== SNAKE GAME ===\n");
        sb.append("Time left: ").append(remaining / 1000.0).append(" s\n");
        sb.append("Food: (").append(food[0]).append(",").append(food[1]).append(")\n");
        for (Snake s : snakes) {
            sb.append("Snake ").append(s.id)
              .append(" [speed=").append(s.speed).append("] ")
              .append("score=").append(s.score)
              .append(" (").append(s.alive ? "alive" : "dead").append(")\n");
        }
        sb.append("(press q + Enter to quit)\n\n");

        // Step 3: top border
        sb.append("+");
        for (int i = 0; i < WIDTH; i++) sb.append("-");
        sb.append("+\n");

        // Step 3b: grid rows
        for (int y = 0; y < HEIGHT; y++) {
            sb.append("|");
            for (int x = 0; x < WIDTH; x++) {
                if (x == food[0] && y == food[1]) {
                    sb.append("O");
                } else if (occupancy[x][y] != -1) {
                    int snakeId = occupancy[x][y];
                    char ch = '?';
                    for (Snake s : snakes) {
                        if (s.id == snakeId) {
                            ch = s.character;
                            break;
                        }
                    }
                    sb.append(ch);
                } else {
                    sb.append(" ");
                }
            }
            sb.append("|\n");
        }

        // Step 3c: bottom border
        sb.append("+");
        for (int i = 0; i < WIDTH; i++) sb.append("-");
        sb.append("+\n");

        // Step 4: print to console
        System.out.print(sb);

        // Step 5: log per-tick debug info
        log("[TICK] Time: " + (elapsedMs / 1000.0) + " s");
        for (Snake s : snakes) {
            int[] h = s.head();
            String headStr = (h != null) ? "(" + h[0] + "," + h[1] + ")" : "none";
            log("  Snake " + s.id + " | alive=" + s.alive + " | head=" + headStr
                + " | dir=(" + s.direction[0] + "," + s.direction[1] + ")"
                + " | score=" + s.score + " | length=" + s.body.size()
                + " | movesThisTick=" + s.willMoveThisTick);
        }
    }

    // ==================== FINAL RESULTS ====================
    static void printResults() {
        log("=== GAME OVER ===");
        for (Snake s : snakes) {
            log("Snake " + s.id +
                " | speed=" + s.speed +
                " | score=" + s.score +
                " | " + (s.alive ? "alive" : "DEAD"));
        }
    }
}