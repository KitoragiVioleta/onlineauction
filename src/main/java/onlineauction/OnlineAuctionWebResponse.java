package onlineauction;

/** Відповідь, сформована виглядом і незалежна від вебфреймворку. */
public record OnlineAuctionWebResponse(int statusCode, Object body) {
}
