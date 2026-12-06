package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A paid app must not be downloadable before the account owns it, and the store's payment page is
 * allowed to live on the gateway's own host while still never being plain http.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class PaidLockTest {

  @Test public void aPaymentPageIsAnyHttpsPageButNeverHttp() {
    assertTrue(Acct.gatewayUrl("https://apk3rade.mangoad.online/buy.php?t=abc"));
    assertTrue("the gateway may live on its own host", Acct.gatewayUrl("https://pay.kashier.io/link/abc"));
    assertFalse("plain http is never a payment page", Acct.gatewayUrl("http://apk3rade.mangoad.online/buy.php"));
    assertFalse(Acct.gatewayUrl(""));
    assertFalse(Acct.gatewayUrl("javascript:alert(1)"));
    assertFalse(Acct.gatewayUrl("https://"));
    assertFalse(Acct.gatewayUrl(null));
  }

  @Test public void ownershipIsRememberedFromTheStoresOwnAnswer() throws Exception {
    Acct.purchase(new JSONObject("{\"app\":{\"slug\":\"paid.one\"},\"owned\":true}"));
    assertTrue(Acct.owned("paid.one"));
    Acct.purchase(new JSONObject("{\"app\":{\"slug\":\"paid.one\"},\"owned\":false}"));
    assertFalse("a revoked entitlement must lock the download again", Acct.owned("paid.one"));
    assertFalse(Acct.owned(""));
    assertFalse(Acct.owned(null));
  }

  @Test public void thePriceComesFromTheStoreAndReadsAsEgyptianPounds() {
    assertEquals("15 جنيه", Acct.price(15, "EGP"));
    assertEquals("54.50 جنيه", Acct.price(54.5, "EGP"));
    assertEquals("15 جنيه", Acct.price(15, ""));
  }
}
