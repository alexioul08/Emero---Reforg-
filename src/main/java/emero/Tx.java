package emero;

import java.util.UUID;

public record Tx(long time, String type, UUID a, UUID b, long amount, String note) {
}
