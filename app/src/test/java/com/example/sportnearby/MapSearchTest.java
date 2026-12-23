package com.example.sportnearby;

import static org.junit.Assert.*;

import java.net.URI;
import org.junit.Test;

public class MapSearchTest {
  @Test
  public void searchCourt() {
    URI uri = URI.create(MapSearch.url(3, null));
    assertEquals("https", uri.getScheme());
    assertEquals("www.google.com", uri.getHost());
    assertEquals("/maps/search/", uri.getPath());
    assertEquals("api=1&query=Теннисные+корты,+Хамовники,+Москва", uri.getQuery());
  }

  @Test
  public void searchStudio() {
    assertEquals(
        "api=1&query=Фитнес-залы,+Хамовники,+Москва",
        URI.create(MapSearch.url(4, null)).getQuery());
  }

  @Test
  public void savedPointTakesPriority() {
    assertEquals("api=1&query=55.73,37.58", URI.create(MapSearch.url(3, "55.73,37.58")).getQuery());
  }
}
