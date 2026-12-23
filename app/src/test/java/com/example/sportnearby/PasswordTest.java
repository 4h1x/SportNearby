package com.example.sportnearby;
import org.junit.Test;
import static org.junit.Assert.*;
public class PasswordTest {
 @Test public void verification() throws Exception{
 byte[] salt=Password.salt();
 String algorithm="PBKDF2WithHmacSHA256";
 byte[] value=Password.derive("Проба123",salt,algorithm);
 assertArrayEquals(value,Password.derive("Проба123",salt,algorithm));
 assertFalse(java.util.Arrays.equals(value,Password.derive("другой",salt,algorithm)));
 assertFalse(java.util.Arrays.equals(value,Password.derive("Проба123",Password.salt(),algorithm)));
 }
}
