package com.example.sportnearby;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class FavoritesTest {
 @Test public void noFavorites(){assertEquals("", ProfileFields.favorites(Collections.emptySet()));}
 @Test public void ordered(){assertEquals("🎾  🏃  ⚽",ProfileFields.favorites(new HashSet<>(Arrays.asList("Футбол","Бег","Теннис"))));}
 @Test public void eachSportHasIcon(){assertEquals(AthleteProfile.sports.length,ProfileFields.icons.length);for(String s:AthleteProfile.sports)assertFalse(ProfileFields.favorites(Collections.singleton(s)).isEmpty());}
}
