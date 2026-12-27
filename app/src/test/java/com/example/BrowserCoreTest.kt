package com.example

import com.example.core.BrowserCoreProvider
import com.example.core.NavigationIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserCoreTest {

  private val core = BrowserCoreProvider.instance

  @Test
  fun `resolves domains localhost and ipv4 addresses`() {
    assertEquals(NavigationIntent.LoadUrl("https://mozilla.org"), core.resolveOmniboxInput("mozilla.org"))
    assertEquals(NavigationIntent.LoadUrl("https://sub.example.co.uk/docs"), core.resolveOmniboxInput("sub.example.co.uk/docs"))
    assertEquals(NavigationIntent.LoadUrl("http://localhost:8080"), core.resolveOmniboxInput("localhost:8080"))
    assertEquals(NavigationIntent.LoadUrl("http://127.0.0.1:3000"), core.resolveOmniboxInput("127.0.0.1:3000"))
    assertEquals(NavigationIntent.LoadUrl("https://192.168.1.1"), core.resolveOmniboxInput("192.168.1.1"))
  }

  @Test
  fun `preserves valid explicit urls and about blank`() {
    assertEquals(NavigationIntent.LoadUrl("https://example.com/path?x=1"), core.resolveOmniboxInput("https://example.com/path?x=1"))
    assertEquals(NavigationIntent.LoadUrl("http://example.com"), core.resolveOmniboxInput("http://example.com"))
    assertEquals(NavigationIntent.LoadUrl("about:blank"), core.resolveOmniboxInput("about:blank"))
  }

  @Test
  fun `rejects empty input and bare schemes`() {
    assertEquals(NavigationIntent.Empty, core.resolveOmniboxInput(""))
    assertEquals(NavigationIntent.Empty, core.resolveOmniboxInput("   "))
    assertEquals(NavigationIntent.Empty, core.resolveOmniboxInput("https://"))
    assertEquals(NavigationIntent.Empty, core.resolveOmniboxInput("http://"))
    assertEquals(NavigationIntent.Empty, core.resolveOmniboxInput("HTTPS://"))
  }

  @Test
  fun `routes search queries and malformed hostnames to google search`() {
    assertEquals(
      NavigationIntent.LoadUrl("https://www.google.com/search?q=pandafox+browser"),
      core.resolveOmniboxInput("pandafox browser"),
    )
    assertEquals(
      NavigationIntent.LoadUrl("https://www.google.com/search?q=a%26b+c%3Fd"),
      core.resolveOmniboxInput("a&b c?d"),
    )
    assertEquals(
      NavigationIntent.LoadUrl("https://www.google.com/search?q=foo..com"),
      core.resolveOmniboxInput("foo..com"),
    )
    assertEquals(
      NavigationIntent.LoadUrl("https://www.google.com/search?q=-bad.com"),
      core.resolveOmniboxInput("-bad.com"),
    )
    assertEquals(
      NavigationIntent.LoadUrl("https://www.google.com/search?q=bad-.com"),
      core.resolveOmniboxInput("bad-.com"),
    )
  }

  @Test
  fun `blocks dangerous uri schemes`() {
    assertEquals(NavigationIntent.BlockedScheme("javascript"), core.resolveOmniboxInput("javascript:alert(1)"))
    assertEquals(NavigationIntent.BlockedScheme("file"), core.resolveOmniboxInput("file:///etc/hosts"))
    assertEquals(NavigationIntent.BlockedScheme("data"), core.resolveOmniboxInput("data:text/html,hi"))
    assertEquals(NavigationIntent.BlockedScheme("content"), core.resolveOmniboxInput("content://settings"))
    assertEquals(NavigationIntent.BlockedScheme("intent"), core.resolveOmniboxInput("intent://host"))
    assertEquals(NavigationIntent.BlockedScheme("vbscript"), core.resolveOmniboxInput("VBSCRIPT:msgbox(1)"))
  }

  @Test
  fun `checks allowed navigation schemes`() {
    assertTrue(core.isAllowedNavigationScheme("https://mozilla.org"))
    assertTrue(core.isAllowedNavigationScheme("http://example.com"))
    assertTrue(core.isAllowedNavigationScheme("about:blank"))
    assertFalse(core.isAllowedNavigationScheme("javascript:void(0)"))
    assertFalse(core.isAllowedNavigationScheme("file:///sdcard/a.txt"))
    assertFalse(core.isAllowedNavigationScheme("ftp://example.com"))
  }

  @Test
  fun `formats display hosts case insensitively`() {
    assertEquals("mozilla.org", core.formatDisplayHost("https://www.mozilla.org/en-US/"))
    assertEquals("EXAMPLE.COM", core.formatDisplayHost("HTTPS://WWW.EXAMPLE.COM/test"))
    assertEquals("site.org", core.formatDisplayHost("http://www.site.org?a=1"))
    assertEquals("example.com", core.formatDisplayHost("https://example.com#section"))
    assertEquals("", core.formatDisplayHost("about:blank"))
    assertEquals("", core.formatDisplayHost(""))
  }
}
