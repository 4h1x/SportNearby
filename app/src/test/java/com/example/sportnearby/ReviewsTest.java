package com.example.sportnearby;
import static org.junit.Assert.*;
import org.junit.Test;
public class ReviewsTest {
 @Test public void initial(){assertEquals("★ 4,5 · 2 отзыва",Reviews.score(0,0));assertEquals("★ 5,0 · 2 отзыва",Reviews.score(4,0));}
 @Test public void recompute(){assertEquals("★ 3,3 · 3 отзыва",Reviews.score(0,1));assertEquals("★ 4,7 · 3 отзыва",Reviews.score(0,5));}
}
