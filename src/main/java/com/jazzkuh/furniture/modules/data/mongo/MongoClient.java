package com.jazzkuh.furniture.modules.data.mongo;

import com.google.gson.Gson;
import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClients;
import org.bson.UuidRepresentation;

public final class MongoClient {
    private final com.mongodb.client.MongoClient mongoClient;
    private final MongoScope scope;

    public MongoClient(String connectionString, Gson gson) {
        ConnectionString parsedConnectionString = new ConnectionString(connectionString);
        String database = parsedConnectionString.getDatabase();
        if (database == null || database.isBlank()) {
            throw new IllegalStateException("The MongoDB connection URI must include a database name, e.g. mongodb://user:password@host:27017/furniture?authSource=admin");
        }

        MongoClientSettings mongoClientSettings = MongoClientSettings.builder().uuidRepresentation(UuidRepresentation.JAVA_LEGACY).applyConnectionString(parsedConnectionString).build();

        this.mongoClient = MongoClients.create(mongoClientSettings);
        this.scope = new MongoScope(this.mongoClient.getDatabase(database), gson);
    }

    public MongoScope getScope() {
        return this.scope;
    }

    public void close() {
        this.mongoClient.close();
    }
}
