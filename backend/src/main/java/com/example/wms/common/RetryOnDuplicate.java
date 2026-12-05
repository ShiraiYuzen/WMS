package com.example.wms.common;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.function.Supplier;

/**
 * 在独立事务中执行写操作；若撞唯一键则整段回滚后换号重试。
 * 不可在「已经标记 rollback-only」的外层事务里 catch 后重试。
 */
public final class RetryOnDuplicate {

    public static final int DEFAULT_ATTEMPTS = 3;

    private RetryOnDuplicate() {
    }

    public static <T> T run(TransactionTemplate tx, String conflictMessage, Supplier<T> action) {
        return run(tx, DEFAULT_ATTEMPTS, conflictMessage, action);
    }

    public static <T> T run(TransactionTemplate tx, int maxAttempts, String conflictMessage, Supplier<T> action) {
        DuplicateKeyException last = null;
        int attempts = Math.max(1, maxAttempts);
        for (int i = 1; i <= attempts; i++) {
            try {
                return tx.execute(status -> action.get());
            } catch (DuplicateKeyException e) {
                last = e;
            } catch (RuntimeException e) {
                if (!isDuplicateKey(e)) {
                    throw e;
                }
                last = e instanceof DuplicateKeyException dke ? dke
                        : new DuplicateKeyException(e.getMessage(), e);
            }
        }
        throw new IllegalStateException(conflictMessage, last);
    }

    public static boolean isDuplicateKey(Throwable e) {
        for (Throwable c = e; c != null; c = c.getCause()) {
            if (c instanceof DuplicateKeyException) return true;
            if (c instanceof SQLIntegrityConstraintViolationException) return true;
            String msg = c.getMessage();
            if (msg != null && msg.toLowerCase().contains("duplicate")) return true;
        }
        return false;
    }
}
