package com.example

import com.example.data.model.CustomProfile
import com.example.data.model.MatchScheduleUtils
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.formatMatchDisplayDate
import com.example.data.model.isHostedBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CustomScheduleExpirationTest {

  private fun calendarAt(daysOffset: Int, hourOfDay: Int, minute: Int): Calendar {
    return MatchScheduleUtils.appCalendar().apply {
      add(Calendar.DAY_OF_YEAR, daysOffset)
      set(Calendar.HOUR_OF_DAY, hourOfDay)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
  }

  private fun formatDay(cal: Calendar): String {
    return MatchScheduleUtils.appDateFormat("d MMM").format(cal.time)
  }

  @Test
  fun pastDateRooms_areExpired() {
    val now = calendarAt(0, 12, 0).timeInMillis
    val twoDaysAgo = formatDay(calendarAt(-2, 10, 0))
    val lastMonth = formatDay(calendarAt(-35, 10, 0))

    assertTrue(MatchScheduleUtils.isCustomProfileExpired(twoDaysAgo, "10:00 AM", now))
    assertTrue(MatchScheduleUtils.isCustomProfileExpired(lastMonth, "10:00 AM", now))
  }

  @Test
  fun todayPastTime_isExpired_todayFutureTime_isActive() {
    val now = calendarAt(0, 14, 30).timeInMillis
    val todayLabel = "Today, ${formatDay(calendarAt(0, 14, 30))}"

    assertTrue(MatchScheduleUtils.isCustomProfileExpired(todayLabel, "10:00 AM", now))
    assertTrue(MatchScheduleUtils.isCustomProfileExpired(todayLabel, "2:30 PM", now))
    assertFalse(MatchScheduleUtils.isCustomProfileExpired(todayLabel, "3:00 PM", now))
  }

  @Test
  fun futureDateRoom_isNotExpired() {
    val now = calendarAt(0, 23, 0).timeInMillis
    val tomorrowLabel = "Tomorrow, ${formatDay(calendarAt(1, 10, 0))}"
    val nextWeek = formatDay(calendarAt(7, 10, 0))

    assertFalse(MatchScheduleUtils.isCustomProfileExpired(tomorrowLabel, "10:00 AM", now))
    assertFalse(MatchScheduleUtils.isCustomProfileExpired(nextWeek, "10:00 AM", now))
  }

  @Test
  fun dateRollover_updatesTomorrowToTodayOnNextDay() {
    val dayOne = MatchScheduleUtils.appCalendar().apply {
      set(2026, Calendar.NOVEMBER, 14, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val dayTwo = MatchScheduleUtils.appCalendar().apply {
      set(2026, Calendar.NOVEMBER, 15, 0, 5, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val dayOneOptions = MatchScheduleUtils.getUpcomingDateOptions(3, dayOne)
    assertEquals("Today, 14 Nov", dayOneOptions[0])
    assertEquals("Tomorrow, 15 Nov", dayOneOptions[1])
    assertEquals("16 Nov", dayOneOptions[2])

    assertEquals("Tomorrow, 15 Nov", formatMatchDisplayDate("Tomorrow, 15 Nov", dayOne))
    assertEquals("Today, 15 Nov", formatMatchDisplayDate("Tomorrow, 15 Nov", dayTwo))

    val dayTwoOptions = MatchScheduleUtils.getUpcomingDateOptions(3, dayTwo)
    assertEquals("Today, 15 Nov", dayTwoOptions[0])
    assertEquals("Tomorrow, 16 Nov", dayTwoOptions[1])
  }

  @Test
  fun isHostedBy_matchesAcrossAuthUidEmailPhoneGameUidAndUsername() {
    val profile = CustomProfile(
      id = "p1",
      name = "KRATOMA",
      uid = "556664466",
      hostUid = "auth_123",
      hostGameUid = "556664466",
      hostPhone = "+91 9876543210",
      hostEmail = "creator@example.com",
      hostActualName = "CreatorOne"
    )
    val defaultUser = UserProfile(name = "Other", uid = "000000000", region = "Asia")

    assertTrue(profile.isHostedBy("auth_123", null, defaultUser))
    assertTrue(profile.isHostedBy("", UserAccount(email = "CREATOR@example.com"), defaultUser))
    assertTrue(profile.isHostedBy("", UserAccount(phone = "9876543210"), defaultUser))
    assertTrue(profile.isHostedBy("", UserAccount(gameUid = "556664466"), defaultUser))
    assertTrue(profile.isHostedBy("", UserAccount(username = "creatorone"), defaultUser))
    assertFalse(profile.isHostedBy("other_auth", UserAccount(username = "Somebody", gameUid = "111222333"), defaultUser))
  }
}
