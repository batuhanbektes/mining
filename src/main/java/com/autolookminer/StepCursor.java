package com.autolookminer;

/** Desen içinde sıradaki adımı hesaplar (tekrarlı, tek sefer, ping-pong). */
public class StepCursor {
    private int index;
    private int direction = 1;

    public int index() { return index; }

    public void reset() {
        index = 0;
        direction = 1;
    }

    /** Tek seferlik modda desen bittiyse false döner. */
    public boolean advance(int size, ModConfig.LoopMode mode) {
        if (size <= 0) return false;
        switch (mode) {
            case ONCE -> {
                if (index + 1 >= size) return false;
                index++;
            }
            case LOOP -> index = (index + 1) % size;
            case PING_PONG -> {
                if (size == 1) return true;
                if (index + direction < 0 || index + direction >= size) direction = -direction;
                index += direction;
            }
        }
        return true;
    }
}
