public class MyDoublyLinkedList {

    static class Node {
        int[] data;     // Cell coordinates {x, y}
        Node prev;      // Previous node in the list
        Node next;      // Next node in the list

        Node(int[] data) {
            this.data = data;
        }
    }

    private Node head;   // First node (snake's head)
    private Node tail;   // Last node (snake's tail)
    private int size;    // Number of nodes

    public MyDoublyLinkedList() {
        this.head = null;
        this.tail = null;
        this.size = 0;
    }

    public void addFirst(int[] data) {
        Node newNode = new Node(data);
        if (isEmpty()) {
            head = newNode;
            tail = newNode;
        } else {
            newNode.next = head;
            head.prev = newNode;
            head = newNode;
        }
        size++;
    }

    public int[] removeLast() {
        if (isEmpty()) {
            return null;
        }
        int[] removedData = tail.data;
        if (head == tail) {
            head = null;
            tail = null;
        } else {
            tail = tail.prev;
            tail.next = null;
        }
        size--;
        return removedData;
    }

    public int[] getFirst() {
        if (isEmpty()) {
            return null;
        }
        return head.data;
    }

    public int[] getLast() {
        if (isEmpty()) {
            return null;
        }
        return tail.data;
    }

    public int[] get(int index) {
        if (index < 0 || index >= size) {
            return null;
        }
        Node current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current.data;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}