from onlineauction.auction_status import AuctionStatus


def test_all_statuses_and_labels():
    assert len(AuctionStatus) == 7
    assert AuctionStatus.ACTIVE.get_label() == "Активні торги"
