package storage;

import interfaces.ID;

import java.io.Serializable;
import java.util.ArrayList;

/*
 * Generic ID-based list used across the hospital project.
 * <T extends ID> means this list can hold any class that implements ID
 * (such as Person, Department, Room, Bill, or Payment) and prevents
 * duplicate IDs from being inserted.
 *
 * getAll() returns a fresh copy of the internal list so outside code
 * cannot accidentally delete or modify stored records directly.
 */
public class RecordList<T extends ID> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<T> items = new ArrayList<T>();


    // Unique item insertion
    public boolean add(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }

        if (containsId(item.getID())) {
            return false;
        }

        items.add(item);

        return true;
    }


    // Exact ID lookup (ignores accidental leading or trailing spaces)
    public T findById(String id) {
        if (id == null) {
            return null;
        }

        String target = id.strip();

        for (int i = 0; i < items.size(); i++) {
            T item = items.get(i);
            if (target.equals(item.getID())) {
                return item;
            }
        }

        return null;
    }


    // Case-insensitive ID lookup (ignores accidental leading or trailing spaces)
    public T findByIdIgnoreCase(String id) {
        if (id == null) {
            return null;
        }

        String target = id.strip();

        for (int i = 0; i < items.size(); i++) {
            T item = items.get(i);
            if (target.equalsIgnoreCase(item.getID())) {
                return item;
            }
        }

        return null;
    }


    public boolean containsId(String id) {
        return findById(id) != null;
    }


    public boolean containsIdIgnoreCase(String id) {
        return findByIdIgnoreCase(id) != null;
    }


    // Item removal by ID
    public boolean removeById(String id) {
        if (id == null) {
            return false;
        }

        String target = id.strip();

        for (int i = 0; i < items.size(); i++) {
            if (target.equals(items.get(i).getID())) {
                items.remove(i);
                return true;
            }
        }

        return false;
    }


    // Defensive copy of all items
    public ArrayList<T> getAll() {
        return new ArrayList<T>(items);
    }


    public int size() {
        return items.size();
    }


    public boolean isEmpty() {
        return items.isEmpty();
    }
}
