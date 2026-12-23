package com.example.sportnearby;
import org.junit.Test;
import static org.junit.Assert.*;
public class TrainingPriceTest {
 @Test public void oldHistory(){
 TrainingPrice p=new TrainingPrice("Тренер\n60 мин   /   3000 ₽",-1);
 assertEquals(3000,p.total);assertEquals("Тренер\n60 мин",p.description);
 }
 @Test public void current(){assertEquals("2\u00a0700 ₽",new TrainingPrice("60 мин",2700).formatted());}
 @Test public void missing(){assertEquals(-1,new TrainingPrice("Без суммы",-1).total);}
}
