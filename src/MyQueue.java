/**
 * Class: MyQueue
 *
 * A custom FIFO (First In First Out) queue implementation written from scratch.
 * Used by BFS to explore cells in the correct order.
 */
public class MyQueue {

    static class Node {
        int[] data;     // Cell coordinates {x, y}
        Node next;      // Next node in the queue

        Node(int[] data) {
            this.data = data;
        }
    }

    private Node front;   // Node at the front (dequeue from here)
    private Node rear;    // Node at the back (enqueue here)
    private int size;     // Number of nodes

    public MyQueue() {
        this.front = null;
        this.rear = null;
        this.size = 0;
    }

    public void enqueue(int[] data) {
        Node newNode = new Node(data);
        if (isEmpty()) {
            front = newNode;
            rear = newNode;
        } else {
            rear.next = newNode;
            rear = newNode;
        }
        size++;
    }

    public int[] dequeue() {
        if (isEmpty()) {
            return null;
        }
        int[] removedData = front.data;
        front = front.next;
        if (front == null) {
            rear = null;
        }
        size--;
        return removedData;
    }

    public int[] peek() {
        if (isEmpty()) {
            return null;
        }
        return front.data;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }
}