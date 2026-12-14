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
                bid_id TEXT,
                lot_id TEXT NOT NULL,
                amount TEXT NOT NULL,
                submitted_at TEXT NOT NULL,
                bidder_id TEXT NOT NULL,
                bidder_name TEXT NOT NULL
            )
            """;

    private static final String INSERT_BID_SQL = """
            INSERT INTO bids (bid_id, lot_id, amount, submitted_at, bidder_id, bidder_name)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String SELECT_BIDS_SQL = """
            SELECT bid_id, lot_id, amount, submitted_at, bidder_id, bidder_name
            FROM bids
            ORDER BY row_id
            """;

    private static final String EXISTS_BID_SQL = "SELECT 1 FROM bids WHERE bid_id = ?";
    private static final String UPDATE_BID_SQL = """
            UPDATE bids SET amount = ?, bidder_id = ?, bidder_name = ?
            WHERE bid_id = ?
            """;
    private static final String DELETE_BID_SQL = "DELETE FROM bids WHERE bid_id = ?";
    private static final String CREATE_BID_ID_INDEX_SQL =
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_bids_bid_id ON bids(bid_id)";

    private final Connection connection;

    @Inject
    public SqliteBidPersistenceService(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "З’єднання з SQLite не може бути null");
        initializeSchema();
    }

    @Override
    public synchronized void clearBids() {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM bids");
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося очистити попередні ставки", exception);
        }
    }

    @Override
    public synchronized void saveBid(String lotId, Bid bid) {
        BidRecord record = BidRecord.from(lotId, bid);
        try (PreparedStatement statement = connection.prepareStatement(INSERT_BID_SQL)) {
            statement.setString(1, record.bidId());
            statement.setString(2, record.lotId());
            statement.setString(3, record.amount().toPlainString());
            statement.setString(4, record.submittedAt().toString());
            statement.setString(5, record.bidderId());
            statement.setString(6, record.bidderName());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося зберегти прийняту ставку", exception);
        }
    }

    @Override
    public synchronized List<BidRecord> findAllBids() {
        List<BidRecord> bids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SELECT_BIDS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                try {
                    bids.add(new BidRecord(
                            resultSet.getString("bid_id"),
                            resultSet.getString("lot_id"),
                            new BigDecimal(resultSet.getString("amount")),
                            LocalDateTime.parse(resultSet.getString("submitted_at")),
                            resultSet.getString("bidder_id"),
                            resultSet.getString("bidder_name")));
                } catch (IllegalArgumentException | DateTimeParseException exception) {
                    throw new BidPersistenceException("Збережений запис ставки має некоректний формат", exception);
                }
            }
            return List.copyOf(bids);
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося прочитати збережені ставки", exception);
        }
    }

    @Override
    public synchronized boolean bidIdExists(String bidId) {
        try (PreparedStatement statement = connection.prepareStatement(EXISTS_BID_SQL)) {
            statement.setString(1, bidId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося перевірити ідентифікатор ставки", exception);
        }
    }

    @Override
    public synchronized boolean updateBid(String bidId, BigDecimal amount, String bidderId, String bidderName) {
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_BID_SQL)) {
            statement.setString(1, amount.toPlainString());
            statement.setString(2, bidderId);
            statement.setString(3, bidderName);
            statement.setString(4, bidId);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося виправити ставку", exception);
        }
    }

    @Override
    public synchronized boolean deleteBid(String bidId) {
        try (PreparedStatement statement = connection.prepareStatement(DELETE_BID_SQL)) {
            statement.setString(1, bidId);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new BidPersistenceException("Не вдалося видалити ставку", exception);
        }
    }

    private void initializeSchema() {
        boolean originalAutoCommit = true;
        boolean restoreAutoCommit = false;
        try {
            originalAutoCommit = connection.getAutoCommit();
            restoreAutoCommit = true;
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute(CREATE_TABLE_SQL);
                if (!hasBidIdColumn(statement)) {
                    statement.executeUpdate("ALTER TABLE bids ADD COLUMN bid_id TEXT");
                }
                statement.executeUpdate("DELETE FROM bids WHERE bid_id IS NULL OR TRIM(bid_id) = ''");
                statement.execute(CREATE_BID_ID_INDEX_SQL);
            }
            connection.commit();
        } catch (SQLException exception) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw new BidPersistenceException("Не вдалося підготувати таблицю ставок SQLite", exception);
        } finally {
            if (restoreAutoCommit) {
                try {
                    connection.setAutoCommit(originalAutoCommit);
                } catch (SQLException exception) {
                    throw new BidPersistenceException("Не вдалося завершити ініціалізацію SQLite", exception);
                }
            }
        }
    }

    private boolean hasBidIdColumn(Statement statement) throws SQLException {
        try (ResultSet columns = statement.executeQuery("PRAGMA table_info(bids)")) {
            while (columns.next()) {
                if ("bid_id".equalsIgnoreCase(columns.getString("name"))) {
                    return true;
                }
            }
            return false;
        }
    }
}
