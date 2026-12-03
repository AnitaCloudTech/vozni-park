package rs.vozni355.a.rest;

import rs.vozni355.a.exception.BadRequestException;

final class QueryParams {

    private QueryParams() {
    }

    /** Missing or empty -> no filter. Unknown value -> 400, same as Spring's type mismatch. */
    static <E extends Enum<E>> E enumValue(Class<E> type, String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, raw.trim());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid value '" + raw + "' for parameter '" + name + "'");
        }
    }
}
