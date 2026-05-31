package services;

public final class PersistenceFactory {
    private PersistenceFactory() {
    }

    public static PersistenceService create() {
        DatabaseManager databaseManager = new DatabaseManager();
        if (databaseManager.isEnabled()) {
            return new DatabasePersistenceService();
        }
        return new FilePersistenceService();
    }
}