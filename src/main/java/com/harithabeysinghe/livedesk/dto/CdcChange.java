package com.harithabeysinghe.livedesk.dto;

/**
 * Common shape of a Debezium change event after the ExtractNewRecordState transform:
 * the row's columns plus "__op", "__source_ts_ms" and "__deleted" metadata fields.
 */
public interface CdcChange {

    /** c = insert, u = update, d = delete, r = initial snapshot read. */
    String op();

    /** Commit time of the change in the source database (epoch millis). */
    Long sourceTsMs();

    /** "true" for deletes (delete.tombstone.handling.mode=rewrite). */
    String deleted();

    default boolean isDelete() {
        return "true".equals(deleted()) || "d".equals(op());
    }

    default long sourceTsOrZero() {
        return sourceTsMs() == null ? 0L : sourceTsMs();
    }
}
