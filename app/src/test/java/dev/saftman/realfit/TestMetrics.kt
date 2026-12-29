package dev.saftman.realfit

import org.junit.Assert.*
import org.junit.Test
import org.bouncycastle.crypto.InvalidCipherTextException

class TestMetrics {
    @Test fun profileRequiresPlausibleValuesAndDate() {
        val p = Plan(heightCm=175.5,ageYears=30,ageRecorded="2026-01-02",trainingDays=3)
        assertTrue(p.profileComplete())
        assertFalse(Plan().profileComplete())
        assertFalse(p.copy(heightCm=1.75).profileComplete())
        assertFalse(p.copy(heightCm=Double.NaN).profileComplete())
        assertFalse(p.copy(ageYears=0).profileComplete())
        assertFalse(p.copy(ageYears=126).profileComplete())
        assertFalse(p.copy(ageRecorded=null).profileComplete())
        assertFalse(p.copy(trainingDays=8).profileComplete())
        assertTrue(p.copy(trainingDays=null).profileComplete())
    }

    @Test fun oneTrainingDayEvenWithMultipleSessions() {
        val zone = java.time.ZoneId.of("Europe/Vienna")
        val today = java.time.LocalDate.of(2026,3,31)
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val session = Workout(start,"Cardio",60,null,null,true)
        val list = listOf(session,session.copy(start=start+60000,kind="Kraft"),
            session.copy(start=start-60000,finished=false),session.copy(start=start-180000,seconds=0))
        assertEquals(1,activeDays(list,today,zone))
        assertEquals(2,activeDays(list+session.copy(start=start-90000),today,zone))
        assertEquals(0,activeDays(list,today.plusDays(7),zone))
    }
    @Test fun personalGoal() {
        assertEquals(1,level(359,60).number)
        assertEquals(2,level(360,60).number)
        assertEquals(3,level(1440,60).number)
        assertEquals(4,level(3600,60).number)
        assertEquals(3,level(3600,90).number)
    }

    @Test fun rollingWindowDropsOldSessionsAcrossDst() {
        val zone = java.time.ZoneId.of("Europe/Vienna")
        val today = java.time.LocalDate.of(2026,3,31)
        val start = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val w = Workout(start,"Cardio",3600,null,null,true)
        val list = listOf(w,w.copy(start=start-1),w.copy(kind="Fokus"),w.copy(finished=false))
        assertEquals(3600L,weeklySeconds(list,"Cardio",today,zone))
        assertEquals(0L,weeklySeconds(list,"Cardio",today.plusDays(1),zone))
    }

    @Test fun speedNeedsDistanceAndTime() {
        assertNull(averageSpeed(null,300))
        assertNull(averageSpeed(10.0,0))
        assertNull(averageSpeed(0.0,15))
        assertEquals(12.0,averageSpeed(1000.0,300)!!,0.00001)
    }
    @Test fun historySpeedWeightsEachSessionByDuration() {
        val short = Workout(0,"Cardio",300,1000.0,null,true)
        val long = short.copy(seconds=900)
        assertEquals(6.0,historyAverageSpeed(listOf(short,long))!!,0.00001)
    }

    @Test fun historySpeedExcludesWorkoutsWithoutValidGpsMeasurements() {
        val valid = Workout(0,"Cardio",300,1000.0,null,true)
        val excluded = listOf(valid.copy(finished=false),valid.copy(meters=null),
            valid.copy(meters=Double.NaN),valid.copy(meters=Double.POSITIVE_INFINITY),
            valid.copy(meters=-5.0),valid.copy(meters=0.0),valid.copy(seconds=0))
        assertEquals(12.0,historyAverageSpeed(excluded+valid)!!,0.00001)
        assertNull(historyAverageSpeed(excluded))
        assertNull(historyAverageSpeed(emptyList()))
    }

    @Test fun eightBit() = assertEquals(Pulse(77, emptyList()),parsePulse(byteArrayOf(0,77)))
    @Test fun unsigned() = assertEquals(190,parsePulse(byteArrayOf(0,-66))?.bpm)
    @Test fun contactMissing() = assertNull(parsePulse(byteArrayOf(4,77)))
    @Test fun multipleRrWithEnergyAndWideBpm() {
        assertEquals(Pulse(75,listOf(1000.0,750.0)),
            parsePulse(byteArrayOf(31,75,0,9,0,0,4,0,3)))
    }
    @Test fun truncatedFrames() {
        for (frame in listOf(byteArrayOf(),byteArrayOf(1,70),byteArrayOf(16,80,2),
            byteArrayOf(8,70),byteArrayOf(16,60))) assertNull(parsePulse(frame))
    }
    @Test fun qualityGate() {
        val window = RrWindow()
        assertNull(window.update(List(29) { 800.0 }))
        assertEquals(2,window.update(listOf(810.0)))
        assertNull(window.update(listOf(1500.0)))
        assertNull(window.update(listOf(800.0)))
    }
    @Test fun levels() {
        assertEquals(listOf(1,1,2,2,3,3,4,4),
            listOf(0L,1799,1800,7199,7200,17999,18000,90000).map { level(it).number })
        assertEquals(.5f,level(900).fraction)
    }
    @Test fun noTransientWeights() {
        assertNull(finalWeight(byteArrayOf(2,48,1,20),1800000000000L))
        assertNull(finalWeight(byteArrayOf(20,-96,49),1800000000000L))
    }
    @Test fun finalRecord() {
        val value = "0,0,6543,2,1700000000".toByteArray()
        val bytes = byteArrayOf(value.size.toByte(),-96) + value
        assertEquals(Weight(1700000000000L,6543,1800000000000L),finalWeight(bytes,1800000000000L))
        assertNull(finalWeight(bytes,1600000000000L))
    }
    @Test(expected=InvalidCipherTextException::class)
    fun rejectsInvalidAuthenticationTag() {
        openRecord(ByteArray(16),ByteArray(4),ByteArray(32))
    }
}
