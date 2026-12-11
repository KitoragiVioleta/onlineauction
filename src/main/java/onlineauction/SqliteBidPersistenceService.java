package onlineauction;

import com.google.inject.Inject;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Зберігає прийняті ставки в локальній базі SQLite. */
public final class SqliteBidPersistenceService implements IBidPersistenceService {
    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS bids (
                row_id INTEGER PRIMARY KEY AUTOINCREMENT,
                lot_id TEXT NOT NULL,
                amount TEXT NOT NULL,
                submitted_at TEXT NOT NULL,
                bidder_id TEXT NOT NULL,
                bidder_name TEXT NOT NULL
            )
            """;

    private static final String INSERT_BID_SQL = """
            INSERT INTO bids (lot_id, amount, submitted_at, bidder_id, bidder_name)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String SELECT_BIDS_SQL = """
            SELECT lot_id, amount, submitted_at, bidder_id, bidder_name
            FROM bids
            ORDER BY row_id
            """;

    private final Connection connection;

    @Inject
    public SqliteBidPersistenceService(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "З’єднання з SQLite не може бути null");
        initializeSchema();
    }

    @Override
    public void clearBids() {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM bids");
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося очистити попередні ставки", exception);
        }
    }

    @Override
    public void saveBid(String lotId, Bid bid) {
        BidRecord record = BidRecord.from(lotId, bid);
        try (PreparedStatement statement = connection.prepareStatement(INSERT_BID_SQL)) {
            statement.setString(1, record.lotId());
            statement.setString(2, record.amount().toPlainString());
            statement.setString(3, record.submittedAt().toString());
            statement.setString(4, record.bidderId());
            statement.setString(5, record.bidderName());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося зберегти прийняту ставку", exception);
        }
    }

    @Override
    public List<BidRecord> findAllBids() {
        List<BidRecord> bids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SELECT_BIDS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                try {
                    bids.add(new BidRecord(
                            resultSet.getString("lot_id"),
                            new BigDecimal(resultSet.getString("amount")),
                            LocalDateTime.parse(resultSet.getString("submitted_at")),
                            resultSet.getString("bidder_id"),
                            resultSet.getString("bidder_name")));
                } catch (NumberFormatException | DateTimeParseException exception) {
                    throw new BidPersistenceException("Збережений запис ставки має некоректний формат", exception);
                }
            }
            return List.copyOf(bids);
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося прочитати збережені ставки", exception);
        }
    }

    private void initializeSchema() {
        try (Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE_SQL);
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося підготувати таблицю ставок SQLite", exception);
        }
    }
}
