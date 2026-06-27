package com.bigdata.userbehavior.model;

import static org.junit.Assert.*;

import org.junit.Test;

public class UserBehaviorRecordTest {
  private UserBehaviorRecord r(int age, int pages) {
    return UserBehaviorRecord.parse(
        "0," + age + ",Female,1,mobile,android,Direct," + pages + ",1,1,1,0,0");
  }

  @Test
  public void parsesAndNormalizes() {
    UserBehaviorRecord x = UserBehaviorRecord.parse("1,21,0,2,0,0,0,4,1,1,0,0,0");
    assertEquals("UNKNOWN", x.sex);
    assertEquals("new", x.userType());
  }

  @Test
  public void ageBoundaries() {
    assertEquals("17-20", r(20, 1).ageBucket());
    assertEquals("21-25", r(21, 1).ageBucket());
    assertEquals("51+", r(100, 1).ageBucket());
    assertEquals("ABNORMAL", r(101, 1).ageBucket());
  }

  @Test
  public void pageBoundaries() {
    assertEquals("1-3", r(20, 3).pageBucket());
    assertEquals("4-6", r(20, 4).pageBucket());
    assertEquals("11-15", r(20, 15).pageBucket());
    assertEquals("16+", r(20, 16).pageBucket());
  }

  @Test(expected = IllegalArgumentException.class)
  public void rejectsWrongFieldCount() {
    UserBehaviorRecord.parse("1,2,3");
  }
}
