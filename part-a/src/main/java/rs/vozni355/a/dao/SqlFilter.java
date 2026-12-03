package rs.vozni355.a.dao;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a WHERE clause from optional filters. Null values are skipped,
 * so "?status=" not being sent simply means "no filter on status".
 */
final class SqlFilter {

    private final List<String> conditions = new ArrayList<>();
    private final List<Object> params = new ArrayList<>();

    SqlFilter eq(String column, Object value) {
        if (value != null) {
            conditions.add(column + " = ?");
            params.add(value);
        }
        return this;
    }

    String where() {
        return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
    }

    /** filter params followed by any extra ones (LIMIT/OFFSET). */
    Object[] params(Object... extra) {
        List<Object> all = new ArrayList<>(params);
        all.addAll(List.of(extra));
        return all.toArray();
    }
}
