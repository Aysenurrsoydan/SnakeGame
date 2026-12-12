public class Snake {
    int id;                              // Unique identifier of the snake
    MyDoublyLinkedList body = new MyDoublyLinkedList(); // Body cells (custom list)
    int speed;                           // Speed factor 1-5 (1 = fastest, 5 = slowest)
    int score;                           // Accumulated score
    boolean alive = true;                // True if snake is alive
    int[] direction = {0, 0};            // Current direction (dx, dy)
    int waitCounter = 0;                 // Ticks remaining until next move
    char character;                      // Display character (#, *, -)
    boolean willMoveThisTick = false;    // True if snake moves this tick

    Snake(int id, int x, int y, int speed) {
        this.id = id;
        this.speed = speed;
        this.score = 0;
        body.addFirst(new int[]{x, y});
    }

    int[] head() { 
        return body.getFirst();
    }

    int[] tail() { 
        return body.getLast();
    }
}
