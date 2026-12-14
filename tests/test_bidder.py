from onlineauction.bidder import Bidder


def test_bidder_role_and_history():
    bidder = Bidder("b", "Олена")
    assert bidder.get_role() == "Учасник торгів"
    assert bidder.submitted_bids == []
