package onlineauction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Координує запити між моделлю та виглядом. */
public final class OnlineAuctionController {
    private final Lot lot;
    private final OnlineAuctionWebView webView;

    public OnlineAuctionController(Lot lot, OnlineAuctionWebView webView) {
        this.lot = Objects.requireNonNull(lot, "Лот не може бути null");
        this.webView = Objects.requireNonNull(webView, "Вигляд не може бути null");
    }

    public OnlineAuctionWebResponse readBids() {
        BidOperationResult<List<BidRecord>> result = lot.readBids();
        return webView.read(result);
    }

    public OnlineAuctionWebResponse addBid(String bidId, BigDecimal amount,
                                           String bidderId, String bidderName) {
        Bid candidate = Bid.request(bidId, amount, bidderId, bidderName);
        BidOperationResult<BidRecord> result = lot.addBid(candidate);
        return webView.added(result);
    }

    public OnlineAuctionWebResponse updateBid(String bidId, BigDecimal amount,
                                              String bidderId, String bidderName) {
        Bid candidate = Bid.request(bidId, amount, bidderId, bidderName);
        BidOperationResult<BidRecord> result = lot.updateBid(bidId, candidate);
        return webView.updated(result);
    }

    public OnlineAuctionWebResponse deleteBid(String bidId) {
        BidOperationResult<BidRecord> result = lot.deleteBid(bidId);
        return webView.deleted(result);
    }

    public OnlineAuctionWebResponse invalidRequest() {
        return webView.invalidRequest();
    }

}
