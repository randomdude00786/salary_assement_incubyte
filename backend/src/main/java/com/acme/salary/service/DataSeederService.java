package com.acme.salary.service;

public interface DataSeederService {

    /**
     * Seeds the database with exchange rates and exactly targetCount deterministic employee records.
     *
     * @param targetCount Total number of employee records to seed (e.g. 10,000)
     * @param batchSize   Number of records to persist per JDBC batch flush
     * @param force       If true, purges existing records and reseeds from scratch
     * @return Number of records seeded
     */
    long seedEmployees(int targetCount, int batchSize, boolean force);

    /**
     * Seeds reference static exchange rates if they do not already exist.
     */
    void seedExchangeRates();

    /**
     * Checks whether the employee table is already seeded.
     */
    boolean isSeeded();
}
