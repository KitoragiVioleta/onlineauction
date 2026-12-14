package onlineauction;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Scopes;
import com.google.inject.assistedinject.FactoryModuleBuilder;
import com.google.inject.Singleton;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Прив’язує сервіс збереження та локальне JDBC-з’єднання в Guice. */
public final class SqliteModule extends AbstractModule {
    @Override
    protected void configure() {
        bind(IBidPersistenceService.class).to(SqliteBidPersistenceService.class).in(Scopes.SINGLETON);
        bind(WebServer.class).to(JavalinWebServer.class).in(Scopes.SINGLETON);
        install(new FactoryModuleBuilder().build(LotFactory.class));
    }

    @Provides
    @Singleton
    Connection provideConnection() {
        Path databasePath = Path.of("target", "onlineauction.db");
        try {
            Files.createDirectories(databasePath.getParent());
            return DriverManager.getConnection("jdbc:sqlite:" + databasePath.toAbsolutePath());
        } catch (IOException | SQLException exception) {
            throw new BidPersistenceException("Не вдалося створити з’єднання з базою даних SQLite", exception);
        }
    }
}
