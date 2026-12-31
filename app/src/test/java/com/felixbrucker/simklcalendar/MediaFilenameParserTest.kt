package com.felixbrucker.simklcalendar

import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.util.MediaFilenameFormatter
import com.felixbrucker.simklcalendar.data.util.MediaFilenameMetadata
import com.felixbrucker.simklcalendar.data.util.MediaFilenameParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaFilenameParserTest {

    @Test
    fun testParseFilenameExamples() {
        // 1. [Erai-raws] Black Clover 2nd Season - 01 [1080p CR WEBRip HEVC AAC][MultiSub][349D6184].mkv
        val f1 = MediaFilenameParser.parse("[Erai-raws] Black Clover 2nd Season - 01 [1080p CR WEBRip HEVC AAC][MultiSub][349D6184].mkv")
        assertEquals("Erai-raws", f1.releaseGroup)
        assertEquals("Black Clover 2nd Season", f1.title)
        assertNull(f1.season)
        assertEquals(1, f1.episodeNumber)
        assertEquals("01", f1.episodeNumberString)
        assertNull(f1.episodeName)
        assertEquals("1080p", f1.quality)
        assertEquals("CR", f1.source)
        assertEquals("WEBRip", f1.format)
        assertEquals("x265", f1.encoder)
        assertEquals("MultiSub", f1.language)
        assertNull(f1.year)
        assertEquals("AAC", f1.audioEncoder)
        assertEquals(".mkv", f1.extension)

        // 2. [Erai-raws] Black Clover 2nd Season - 12 [1080p CR WEB-DL AVC AAC][MultiSub][35286525].mkv
        val f2 = MediaFilenameParser.parse("[Erai-raws] Black Clover 2nd Season - 12 [1080p CR WEB-DL AVC AAC][MultiSub][35286525].mkv")
        assertEquals("Erai-raws", f2.releaseGroup)
        assertEquals("Black Clover 2nd Season", f2.title)
        assertNull(f2.season)
        assertEquals(12, f2.episodeNumber)
        assertEquals("12", f2.episodeNumberString)
        assertNull(f2.episodeName)
        assertEquals("1080p", f2.quality)
        assertEquals("CR", f2.source)
        assertEquals("WEB-DL", f2.format)
        assertEquals("x264", f2.encoder)
        assertEquals("MultiSub", f2.language)
        assertNull(f2.year)
        assertEquals("AAC", f2.audioEncoder)
        assertEquals(".mkv", f2.extension)

        // 3. [Erai-raws] Dark Summoner to Dekiteiru - 10 [1080p HIDIVE WEB-DL AVC AAC][41C29966].mkv
        val f3 = MediaFilenameParser.parse("[Erai-raws] Dark Summoner to Dekiteiru - 10 [1080p HIDIVE WEB-DL AVC AAC][41C29966].mkv")
        assertEquals("Erai-raws", f3.releaseGroup)
        assertEquals("Dark Summoner to Dekiteiru", f3.title)
        assertNull(f3.season)
        assertEquals(10, f3.episodeNumber)
        assertEquals("10", f3.episodeNumberString)
        assertNull(f3.episodeName)
        assertEquals("1080p", f3.quality)
        assertEquals("HIDIVE", f3.source)
        assertEquals("WEB-DL", f3.format)
        assertEquals("x264", f3.encoder)
        assertNull(f3.language)
        assertNull(f3.year)
        assertEquals("AAC", f3.audioEncoder)
        assertEquals(".mkv", f3.extension)

        // 4. Ray.Gunn.2026.1080p.WEBRip.10Bit.DDP5.1.x265-NeoNoir.mkv
        val f4 = MediaFilenameParser.parse("Ray.Gunn.2026.1080p.WEBRip.10Bit.DDP5.1.x265-NeoNoir.mkv")
        assertEquals("NeoNoir", f4.releaseGroup)
        assertEquals("Ray Gunn", f4.title)
        assertNull(f4.season)
        assertNull(f4.episodeNumber)
        assertNull(f4.episodeName)
        assertEquals("1080p", f4.quality)
        assertNull(f4.source)
        assertEquals("WEBRip", f4.format)
        assertEquals("10Bit", f4.encoderExtras)
        assertEquals("x265", f4.encoder)
        assertNull(f4.language)
        assertEquals(2026, f4.year)
        assertEquals("DDP5.1", f4.audioEncoder)
        assertEquals(".mkv", f4.extension)

        // 5. Dreamland.2026.S01E01.Terrence.1080p.CR.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv
        val f5 = MediaFilenameParser.parse("Dreamland.2026.S01E01.Terrence.1080p.CR.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv")
        assertEquals("ToonsHub", f5.releaseGroup)
        assertEquals("Dreamland", f5.title)
        assertEquals(1, f5.season)
        assertEquals(1, f5.episodeNumber)
        assertEquals("01", f5.episodeNumberString)
        assertEquals("Terrence", f5.episodeName)
        assertEquals("1080p", f5.quality)
        assertEquals("CR", f5.source)
        assertEquals("WEB-DL", f5.format)
        assertEquals("x264", f5.encoder)
        assertEquals("JPN", f5.language)
        assertEquals(2026, f5.year)
        assertEquals("AAC2.0", f5.audioEncoder)
        assertEquals(".mkv", f5.extension)

        // 6. [Erai-raws] Tensei shita Daiseijo wa Seijo de Aru Koto wo Hitakakusu - 13 [1080p CR WEB-DL AVC AAC][MultiSub][E88B8E20].mkv
        val f6 = MediaFilenameParser.parse("[Erai-raws] Tensei shita Daiseijo wa Seijo de Aru Koto wo Hitakakusu - 13 [1080p CR WEB-DL AVC AAC][MultiSub][E88B8E20].mkv")
        assertEquals("Erai-raws", f6.releaseGroup)
        assertEquals("Tensei shita Daiseijo wa Seijo de Aru Koto wo Hitakakusu", f6.title)
        assertNull(f6.season)
        assertEquals(13, f6.episodeNumber)
        assertEquals("13", f6.episodeNumberString)
        assertNull(f6.episodeName)
        assertEquals("1080p", f6.quality)
        assertEquals("CR", f6.source)
        assertEquals("WEB-DL", f6.format)
        assertEquals("x264", f6.encoder)
        assertEquals("MultiSub", f6.language)
        assertNull(f6.year)
        assertEquals("AAC", f6.audioEncoder)
        assertEquals(".mkv", f6.extension)

        // 7. Project.Hail.Mary.2026.iNTERNAL.1080p.10bit.WEBRip.2CH.x265.HEVC-PSA.mkv
        val f7 = MediaFilenameParser.parse("Project.Hail.Mary.2026.iNTERNAL.1080p.10bit.WEBRip.2CH.x265.HEVC-PSA.mkv")
        assertEquals("PSA", f7.releaseGroup)
        assertEquals("Project Hail Mary", f7.title)
        assertNull(f7.season)
        assertNull(f7.episodeNumber)
        assertNull(f7.episodeName)
        assertEquals("1080p", f7.quality)
        assertEquals("iNTERNAL", f7.source)
        assertEquals("WEBRip", f7.format)
        assertEquals("10bit", f7.encoderExtras)
        assertEquals("x265", f7.encoder)
        assertNull(f7.language)
        assertEquals(2026, f7.year)
        assertNull(f7.audioEncoder)
        assertEquals(".mkv", f7.extension)

        // 8. The.Falcon.and.the.Winter.Soldier.S01E01.1080p.DSNP.WEBRip.DDP5.1.Atmos.x264-NOGRP.mkv
        val f8 = MediaFilenameParser.parse("The.Falcon.and.the.Winter.Soldier.S01E01.1080p.DSNP.WEBRip.DDP5.1.Atmos.x264-NOGRP.mkv")
        assertEquals("NOGRP", f8.releaseGroup)
        assertEquals("The Falcon and the Winter Soldier", f8.title)
        assertEquals(1, f8.season)
        assertEquals(1, f8.episodeNumber)
        assertEquals("01", f8.episodeNumberString)
        assertNull(f8.episodeName)
        assertEquals("1080p", f8.quality)
        assertEquals("DSNP", f8.source)
        assertEquals("WEBRip", f8.format)
        assertEquals("x264", f8.encoder)
        assertNull(f8.language)
        assertNull(f8.year)
        assertEquals("DDP5.1.Atmos", f8.audioEncoder)
        assertEquals(".mkv", f8.extension)

        // 9. 12.12.12.S01E06.I.Know.Who.You.Are.1080p.ATVP.WEB-DL.ITA.ENG.DDP5.1.Atmos.H.265-G66.mkv
        val f9 = MediaFilenameParser.parse("12.12.12.S01E06.I.Know.Who.You.Are.1080p.ATVP.WEB-DL.ITA.ENG.DDP5.1.Atmos.H.265-G66.mkv")
        assertEquals("G66", f9.releaseGroup)
        assertEquals("12 12 12", f9.title)
        assertEquals(1, f9.season)
        assertEquals(6, f9.episodeNumber)
        assertEquals("06", f9.episodeNumberString)
        assertEquals("I Know Who You Are", f9.episodeName)
        assertEquals("1080p", f9.quality)
        assertEquals("ATVP", f9.source)
        assertEquals("WEB-DL", f9.format)
        assertEquals("x265", f9.encoder)
        assertEquals("ITA.ENG", f9.language)
        assertNull(f9.year)
        assertEquals("DDP5.1.Atmos", f9.audioEncoder)
        assertEquals(".mkv", f9.extension)

        // 10. Lanterns.2026.S01E05.1080p.HEVC.x265-MeGusta.mkv
        val f10 = MediaFilenameParser.parse("Lanterns.2026.S01E05.1080p.HEVC.x265-MeGusta.mkv")
        assertEquals("MeGusta", f10.releaseGroup)
        assertEquals("Lanterns", f10.title)
        assertEquals(1, f10.season)
        assertEquals(5, f10.episodeNumber)
        assertEquals("05", f10.episodeNumberString)
        assertNull(f10.episodeName)
        assertEquals("1080p", f10.quality)
        assertNull(f10.source)
        assertNull(f10.format)
        assertEquals("x265", f10.encoder)
        assertNull(f10.language)
        assertEquals(2026, f10.year)
        assertNull(f10.audioEncoder)
        assertEquals(".mkv", f10.extension)

        // 11. The.Boys.S04E04.1080p.HEVC.x265-MeGusta.mkv
        val f11 = MediaFilenameParser.parse("The.Boys.S04E04.1080p.HEVC.x265-MeGusta.mkv")
        assertEquals("MeGusta", f11.releaseGroup)
        assertEquals("The Boys", f11.title)
        assertEquals(4, f11.season)
        assertEquals(4, f11.episodeNumber)
        assertEquals("04", f11.episodeNumberString)
        assertNull(f11.episodeName)
        assertEquals("1080p", f11.quality)
        assertNull(f11.source)
        assertNull(f11.format)
        assertEquals("x265", f11.encoder)
        assertNull(f11.language)
        assertNull(f11.year)
        assertNull(f11.audioEncoder)
        assertEquals(".mkv", f11.extension)

        // 12. Spider-Man.Brand.New.Day.2026.1080p.WEBRip.10Bit.DDP5.1.x265-NeoNoir.mkv
        val f12 = MediaFilenameParser.parse("Spider-Man.Brand.New.Day.2026.1080p.WEBRip.10Bit.DDP5.1.x265-NeoNoir.mkv")
        assertEquals("NeoNoir", f12.releaseGroup)
        assertEquals("Spider-Man Brand New Day", f12.title)
        assertNull(f12.season)
        assertNull(f12.episodeNumber)
        assertNull(f12.episodeName)
        assertEquals("1080p", f12.quality)
        assertNull(f12.source)
        assertEquals("WEBRip", f12.format)
        assertEquals("10Bit", f12.encoderExtras)
        assertEquals("x265", f12.encoder)
        assertNull(f12.language)
        assertEquals(2026, f12.year)
        assertEquals("DDP5.1", f12.audioEncoder)
        assertEquals(".mkv", f12.extension)

        // 13. Counterattack.2025.1080p.WEB-DL.DUAL.DDP5.1.x265-NeoNoir.mkv
        val f13 = MediaFilenameParser.parse("Counterattack.2025.1080p.WEB-DL.DUAL.DDP5.1.x265-NeoNoir.mkv")
        assertEquals("NeoNoir", f13.releaseGroup)
        assertEquals("Counterattack", f13.title)
        assertNull(f13.season)
        assertNull(f13.episodeNumber)
        assertNull(f13.episodeName)
        assertEquals("1080p", f13.quality)
        assertNull(f13.source)
        assertEquals("WEB-DL", f13.format)
        assertEquals("x265", f13.encoder)
        assertEquals("DUAL", f13.language)
        assertEquals(2025, f13.year)
        assertEquals("DDP5.1", f13.audioEncoder)
        assertEquals(".mkv", f13.extension)

        // 14. [SubsPlease] Kanata kara - 12 (1080p) [6EA97DA1].mkv
        val f14 = MediaFilenameParser.parse("[SubsPlease] Kanata kara - 12 (1080p) [6EA97DA1].mkv")
        assertEquals("SubsPlease", f14.releaseGroup)
        assertEquals("Kanata kara", f14.title)
        assertNull(f14.season)
        assertEquals(12, f14.episodeNumber)
        assertEquals("12", f14.episodeNumberString)
        assertNull(f14.episodeName)
        assertEquals("1080p", f14.quality)
        assertNull(f14.source)
        assertNull(f14.format)
        assertNull(f14.encoder)
        assertNull(f14.language)
        assertNull(f14.year)
        assertNull(f14.audioEncoder)
        assertEquals(".mkv", f14.extension)

        // 15. [HorribleSubs] Parasyte - the maxim - 01 [1080p].mkv
        val f15 = MediaFilenameParser.parse("[HorribleSubs] Parasyte - the maxim - 01 [1080p].mkv")
        assertEquals("HorribleSubs", f15.releaseGroup)
        assertEquals("Parasyte - the maxim", f15.title)
        assertNull(f15.season)
        assertEquals(1, f15.episodeNumber)
        assertEquals("01", f15.episodeNumberString)
        assertNull(f15.episodeName)
        assertEquals("1080p", f15.quality)
        assertNull(f15.source)
        assertNull(f15.format)
        assertNull(f15.encoder)
        assertNull(f15.language)
        assertNull(f15.year)
        assertNull(f15.audioEncoder)
        assertEquals(".mkv", f15.extension)

        // 16. [LeoSubs][The Demon Hunter][2026]E100][1080p HEVC HBR 10Bit][ENG].mkv
        val f16 = MediaFilenameParser.parse("[LeoSubs][The Demon Hunter][2026]E100][1080p HEVC HBR 10Bit][ENG].mkv")
        assertEquals("LeoSubs", f16.releaseGroup)
        assertEquals("The Demon Hunter", f16.title)
        assertNull(f16.season)
        assertEquals(100, f16.episodeNumber)
        assertEquals("100", f16.episodeNumberString)
        assertNull(f16.episodeName)
        assertEquals("1080p", f16.quality)
        assertNull(f16.source)
        assertNull(f16.format)
        assertEquals("HBR 10Bit", f16.encoderExtras)
        assertEquals("x265", f16.encoder)
        assertEquals("ENG", f16.language)
        assertEquals(2026, f16.year)
        assertNull(f16.audioEncoder)
        assertEquals(".mkv", f16.extension)

        // 17. [ASW] Kanata kara - 12 [1080p HEVC][6FEF3AB4].mkv
        val f17 = MediaFilenameParser.parse("[ASW] Kanata kara - 12 [1080p HEVC][6FEF3AB4].mkv")
        assertEquals("ASW", f17.releaseGroup)
        assertEquals("Kanata kara", f17.title)
        assertNull(f17.season)
        assertEquals(12, f17.episodeNumber)
        assertEquals("12", f17.episodeNumberString)
        assertNull(f17.episodeName)
        assertEquals("1080p", f17.quality)
        assertNull(f17.source)
        assertNull(f17.format)
        assertEquals("x265", f17.encoder)
        assertNull(f17.language)
        assertNull(f17.year)
        assertNull(f17.audioEncoder)
        assertEquals(".mkv", f17.extension)

        // 18. Ace.of.Diamond.S04E23.1080p.NF.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv
        val f18 = MediaFilenameParser.parse("Ace.of.Diamond.S04E23.1080p.NF.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv")
        assertEquals("ToonsHub", f18.releaseGroup)
        assertEquals("Ace of Diamond", f18.title)
        assertEquals(4, f18.season)
        assertEquals(23, f18.episodeNumber)
        assertEquals("23", f18.episodeNumberString)
        assertNull(f18.episodeName)
        assertEquals("1080p", f18.quality)
        assertEquals("NF", f18.source)
        assertEquals("WEB-DL", f18.format)
        assertEquals("x264", f18.encoder)
        assertEquals("JPN", f18.language)
        assertNull(f18.year)
        assertEquals("AAC2.0", f18.audioEncoder)
        assertEquals(".mkv", f18.extension)

        // 19. Dragon.Ball.Super.Beerus.S01E11.1080p.CR.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv
        val f19 = MediaFilenameParser.parse("Dragon.Ball.Super.Beerus.S01E11.1080p.CR.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv")
        assertEquals("ToonsHub", f19.releaseGroup)
        assertEquals("Dragon Ball Super Beerus", f19.title)
        assertEquals(1, f19.season)
        assertEquals(11, f19.episodeNumber)
        assertEquals("11", f19.episodeNumberString)
        assertNull(f19.episodeName)
        assertEquals("1080p", f19.quality)
        assertEquals("CR", f19.source)
        assertEquals("WEB-DL", f19.format)
        assertEquals("x264", f19.encoder)
        assertEquals("JPN", f19.language)
        assertNull(f19.year)
        assertEquals("AAC2.0", f19.audioEncoder)
        assertEquals(".mkv", f19.extension)

        // 20. [Judas] Chii Fuyo - S01E01.mkv
        val f20 = MediaFilenameParser.parse("[Judas] Chii Fuyo - S01E01.mkv")
        assertEquals("Judas", f20.releaseGroup)
        assertEquals("Chii Fuyo", f20.title)
        assertEquals(1, f20.season)
        assertEquals(1, f20.episodeNumber)
        assertEquals("01", f20.episodeNumberString)
        assertNull(f20.episodeName)
        assertNull(f20.quality)
        assertNull(f20.source)
        assertNull(f20.format)
        assertNull(f20.encoder)
        assertNull(f20.language)
        assertNull(f20.year)
        assertNull(f20.audioEncoder)
        assertEquals(".mkv", f20.extension)

        // 21. The.Laid-Off.Cheat-Granting.Mage.Enjoys.a.Second.Lease.on.Life.S01E01.1080p.BILI.WEB-DL.JPN.AAC2.0.H.265.MSubs-ToonsHub.mkv
        val f21 = MediaFilenameParser.parse("The.Laid-Off.Cheat-Granting.Mage.Enjoys.a.Second.Lease.on.Life.S01E01.1080p.BILI.WEB-DL.JPN.AAC2.0.H.265.MSubs-ToonsHub.mkv")
        assertEquals("ToonsHub", f21.releaseGroup)
        assertEquals("The Laid-Off Cheat-Granting Mage Enjoys a Second Lease on Life", f21.title)
        assertEquals(1, f21.season)
        assertEquals(1, f21.episodeNumber)
        assertEquals("01", f21.episodeNumberString)
        assertNull(f21.episodeName)
        assertEquals("1080p", f21.quality)
        assertEquals("BILI", f21.source)
        assertEquals("WEB-DL", f21.format)
        assertEquals("x265", f21.encoder)
        assertEquals("JPN", f21.language)
        assertNull(f21.year)
        assertEquals("AAC2.0", f21.audioEncoder)
        assertEquals(".mkv", f21.extension)

        // 22. [Yameii] The Laid-Off Cheat-Granting Mage Enjoys a Second Lease on Life - S01E01 [English Dub] [CR WEB-DL 1080p H264 AAC] [A619AFEB].mkv
        val f22 = MediaFilenameParser.parse("[Yameii] The Laid-Off Cheat-Granting Mage Enjoys a Second Lease on Life - S01E01 [English Dub] [CR WEB-DL 1080p H264 AAC] [A619AFEB].mkv")
        assertEquals("Yameii", f22.releaseGroup)
        assertEquals("The Laid-Off Cheat-Granting Mage Enjoys a Second Lease on Life", f22.title)
        assertEquals(1, f22.season)
        assertEquals(1, f22.episodeNumber)
        assertEquals("01", f22.episodeNumberString)
        assertNull(f22.episodeName)
        assertEquals("1080p", f22.quality)
        assertEquals("CR", f22.source)
        assertEquals("WEB-DL", f22.format)
        assertEquals("x264", f22.encoder)
        assertEquals("English Dub", f22.language)
        assertNull(f22.year)
        assertEquals("AAC", f22.audioEncoder)
        assertEquals(".mkv", f22.extension)

        // 23. The.Laid-Off.Cheat-Granting.Mage.Enjoys.a.Second.Lease.on.Life.2026.S01E01.1080p.CR.WEB-DL.DUAL.DDP2.0.H.264-AnoZu.mkv
        val f23 = MediaFilenameParser.parse("The.Laid-Off.Cheat-Granting.Mage.Enjoys.a.Second.Lease.on.Life.2026.S01E01.1080p.CR.WEB-DL.DUAL.DDP2.0.H.264-AnoZu.mkv")
        assertEquals("AnoZu", f23.releaseGroup)
        assertEquals("The Laid-Off Cheat-Granting Mage Enjoys a Second Lease on Life", f23.title)
        assertEquals(1, f23.season)
        assertEquals(1, f23.episodeNumber)
        assertEquals("01", f23.episodeNumberString)
        assertNull(f23.episodeName)
        assertEquals("1080p", f23.quality)
        assertEquals("CR", f23.source)
        assertEquals("WEB-DL", f23.format)
        assertEquals("x264", f23.encoder)
        assertEquals("DUAL", f23.language)
        assertEquals(2026, f23.year)
        assertEquals("DDP2.0", f23.audioEncoder)
        assertEquals(".mkv", f23.extension)

        // 24. The.Quiet.Harbor.2024.1080p.WEB-DL.DDP5.1.H.264-FLUX.mkv
        val u1 = MediaFilenameParser.parse("The.Quiet.Harbor.2024.1080p.WEB-DL.DDP5.1.H.264-FLUX.mkv")
        assertEquals("FLUX", u1.releaseGroup)
        assertEquals("The Quiet Harbor", u1.title)
        assertEquals(2024, u1.year)
        assertEquals("1080p", u1.quality)
        assertNull(u1.source)
        assertEquals("WEB-DL", u1.format)
        assertEquals("x264", u1.encoder)
        assertEquals("DDP5.1", u1.audioEncoder)
        assertEquals(".mkv", u1.extension)

        // 25. Night.Market.1998.720p.BluRay.x264-SPARKS.mkv
        val u2 = MediaFilenameParser.parse("Night.Market.1998.720p.BluRay.x264-SPARKS.mkv")
        assertEquals("SPARKS", u2.releaseGroup)
        assertEquals("Night Market", u2.title)
        assertEquals(1998, u2.year)
        assertEquals("720p", u2.quality)
        assertNull(u2.source)
        assertEquals("BluRay", u2.format)
        assertEquals("x264", u2.encoder)
        assertNull(u2.audioEncoder)
        assertEquals(".mkv", u2.extension)

        // 26. Glass.Horizon.2025.2160p.UHD.BluRay.x265.10bit.HDR.TrueHD.7.1.Atmos-SWTYBLZ.mkv
        val u3 = MediaFilenameParser.parse("Glass.Horizon.2025.2160p.UHD.BluRay.x265.10bit.HDR.TrueHD.7.1.Atmos-SWTYBLZ.mkv")
        assertEquals("SWTYBLZ", u3.releaseGroup)
        assertEquals("Glass Horizon", u3.title)
        assertEquals(2025, u3.year)
        assertEquals("2160p", u3.quality)
        assertNull(u3.source)
        assertEquals("BluRay", u3.format)
        assertEquals("10bit HDR", u3.encoderExtras)
        assertEquals("x265", u3.encoder)
        assertEquals("TrueHD.7.1.Atmos", u3.audioEncoder)
        assertEquals(".mkv", u3.extension)

        // 27. Winter.Train.2023.1080p.WEBRip.x265-RARBG.mp4
        val u4 = MediaFilenameParser.parse("Winter.Train.2023.1080p.WEBRip.x265-RARBG.mp4")
        assertEquals("RARBG", u4.releaseGroup)
        assertEquals("Winter Train", u4.title)
        assertEquals(2023, u4.year)
        assertEquals("1080p", u4.quality)
        assertNull(u4.source)
        assertEquals("WEBRip", u4.format)
        assertEquals("x265", u4.encoder)
        assertNull(u4.audioEncoder)
        assertEquals(".mp4", u4.extension)

        // 28. Paper.Crowns.2019.BDRip.x264-ROVERS.avi
        val u5 = MediaFilenameParser.parse("Paper.Crowns.2019.BDRip.x264-ROVERS.avi")
        assertEquals("ROVERS", u5.releaseGroup)
        assertEquals("Paper Crowns", u5.title)
        assertEquals(2019, u5.year)
        assertNull(u5.quality)
        assertNull(u5.source)
        assertEquals("BDRip", u5.format)
        assertEquals("x264", u5.encoder)
        assertNull(u5.audioEncoder)
        assertEquals(".avi", u5.extension)

        // 29. Echo.Valley.2022.2160p.UHD.BluRay.REMUX.DV.HDR10Plus.DTS-HD.MA.5.1.HEVC-CiNEPHiLES.mkv
        val u6 = MediaFilenameParser.parse("Echo.Valley.2022.2160p.UHD.BluRay.REMUX.DV.HDR10Plus.DTS-HD.MA.5.1.HEVC-CiNEPHiLES.mkv")
        assertEquals("CiNEPHiLES", u6.releaseGroup)
        assertEquals("Echo Valley", u6.title)
        assertEquals(2022, u6.year)
        assertEquals("2160p", u6.quality)
        assertNull(u6.source)
        assertEquals("REMUX", u6.format)
        assertEquals("DV HDR10Plus", u6.encoderExtras)
        assertEquals("x265", u6.encoder)
        assertEquals("DTS-HD.MA.5.1", u6.audioEncoder)
        assertEquals(".mkv", u6.extension)

        // 30. Copper.Sky.2024.1080p.AMZN.WEB-DL.HYBRID.DDP5.1.Atmos.H.264-KITSUNE.mkv
        val u7 = MediaFilenameParser.parse("Copper.Sky.2024.1080p.AMZN.WEB-DL.HYBRID.DDP5.1.Atmos.H.264-KITSUNE.mkv")
        assertEquals("KITSUNE", u7.releaseGroup)
        assertEquals("Copper Sky", u7.title)
        assertEquals(2024, u7.year)
        assertEquals("1080p", u7.quality)
        assertEquals("AMZN", u7.source)
        assertEquals("WEB-DL", u7.format)
        assertEquals("x264", u7.encoder)
        assertEquals("DDP5.1.Atmos", u7.audioEncoder)
        assertEquals(".mkv", u7.extension)

        // 31. Last.Ferry.2020.PROPER.1080p.BluRay.x264-GECKOS.mkv
        val u8 = MediaFilenameParser.parse("Last.Ferry.2020.PROPER.1080p.BluRay.x264-GECKOS.mkv")
        assertEquals("GECKOS", u8.releaseGroup)
        assertEquals("Last Ferry", u8.title)
        assertEquals(2020, u8.year)
        assertEquals("1080p", u8.quality)
        assertNull(u8.source)
        assertEquals("BluRay", u8.format)
        assertEquals("x264", u8.encoder)
        assertNull(u8.audioEncoder)
        assertEquals(".mkv", u8.extension)

        // 32. Sunlit.Ruins.1987.CRITERION.REMASTERED.1080p.BluRay.FLAC.1.0.x264-DON.mkv
        val u9 = MediaFilenameParser.parse("Sunlit.Ruins.1987.CRITERION.REMASTERED.1080p.BluRay.FLAC.1.0.x264-DON.mkv")
        assertEquals("DON", u9.releaseGroup)
        assertEquals("Sunlit Ruins", u9.title)
        assertEquals(1987, u9.year)
        assertEquals("1080p", u9.quality)
        assertNull(u9.source)
        assertEquals("BluRay", u9.format)
        assertEquals("x264", u9.encoder)
        assertEquals("FLAC.1.0", u9.audioEncoder)
        assertEquals(".mkv", u9.extension)

        // 33. Apex.Drift.2023.IMAX.ENHANCED.OPEN.MATTE.2160p.DSNP.WEB-DL.DV.DDP5.1.Atmos.H.265-FLUX.mkv
        val u10 = MediaFilenameParser.parse("Apex.Drift.2023.IMAX.ENHANCED.OPEN.MATTE.2160p.DSNP.WEB-DL.DV.DDP5.1.Atmos.H.265-FLUX.mkv")
        assertEquals("FLUX", u10.releaseGroup)
        assertEquals("Apex Drift", u10.title)
        assertEquals(2023, u10.year)
        assertEquals("2160p", u10.quality)
        assertEquals("DSNP", u10.source)
        assertEquals("WEB-DL", u10.format)
        assertEquals("DV", u10.encoderExtras)
        assertEquals("x265", u10.encoder)
        assertEquals("DDP5.1.Atmos", u10.audioEncoder)
        assertEquals(".mkv", u10.extension)

        // 34. Red.Cedar.2021.EXTENDED.UNRATED.DIRECTORS.CUT.DC.1080p.BluRay.x264-AMIABLE.mkv
        val u11 = MediaFilenameParser.parse("Red.Cedar.2021.EXTENDED.UNRATED.DIRECTORS.CUT.DC.1080p.BluRay.x264-AMIABLE.mkv")
        assertEquals("AMIABLE", u11.releaseGroup)
        assertEquals("Red Cedar", u11.title)
        assertEquals(2021, u11.year)
        assertEquals("1080p", u11.quality)
        assertNull(u11.source)
        assertEquals("BluRay", u11.format)
        assertEquals("x264", u11.encoder)
        assertNull(u11.audioEncoder)
        assertEquals(".mkv", u11.extension)

        // 35. La.Casa.del.Viento.2022.MULTi.TRUEFRENCH.SUBFRENCH.1080p.BluRay.x264-LOST.mkv
        val u12 = MediaFilenameParser.parse("La.Casa.del.Viento.2022.MULTi.TRUEFRENCH.SUBFRENCH.1080p.BluRay.x264-LOST.mkv")
        assertEquals("LOST", u12.releaseGroup)
        assertEquals("La Casa del Viento", u12.title)
        assertEquals(2022, u12.year)
        assertEquals("1080p", u12.quality)
        assertNull(u12.source)
        assertEquals("BluRay", u12.format)
        assertEquals("x264", u12.encoder)
        assertEquals("MULTi", u12.language)
        assertNull(u12.audioEncoder)
        assertEquals(".mkv", u12.extension)

        // 36. Static.Bloom.2025.REAL.PROPER.READNFO.1080p.HDTV.x264-BATV.mkv
        val u13 = MediaFilenameParser.parse("Static.Bloom.2025.REAL.PROPER.READNFO.1080p.HDTV.x264-BATV.mkv")
        assertEquals("BATV", u13.releaseGroup)
        assertEquals("Static Bloom", u13.title)
        assertEquals(2025, u13.year)
        assertEquals("1080p", u13.quality)
        assertNull(u13.source)
        assertEquals("HDTV", u13.format)
        assertEquals("x264", u13.encoder)
        assertNull(u13.audioEncoder)
        assertEquals(".mkv", u13.extension)

        // 37. Hollow.Point.2016.LIMITED.FESTiVAL.LiNE.XviD-NOGRP.avi
        val u14 = MediaFilenameParser.parse("Hollow.Point.2016.LIMITED.FESTiVAL.LiNE.XviD-NOGRP.avi")
        assertEquals("NOGRP", u14.releaseGroup)
        assertEquals("Hollow Point", u14.title)
        assertEquals(2016, u14.year)
        assertNull(u14.quality)
        assertNull(u14.source)
        assertNull(u14.format)
        assertEquals("XviD", u14.encoder)
        assertNull(u14.audioEncoder)
        assertEquals(".avi", u14.extension)

        // 38. Deep.Current.2018.3D.HSBS.1080p.BluRay.x264-PSYCHD.mkv
        val u15 = MediaFilenameParser.parse("Deep.Current.2018.3D.HSBS.1080p.BluRay.x264-PSYCHD.mkv")
        assertEquals("PSYCHD", u15.releaseGroup)
        assertEquals("Deep Current", u15.title)
        assertEquals(2018, u15.year)
        assertEquals("1080p", u15.quality)
        assertNull(u15.source)
        assertEquals("BluRay", u15.format)
        assertEquals("x264", u15.encoder)
        assertNull(u15.audioEncoder)
        assertEquals(".mkv", u15.extension)

        // 39. Moon.Orchard.2024.INTERNAL.STV.LiMiTED.720p.BluRay.x264-iKA.mkv
        val u16 = MediaFilenameParser.parse("Moon.Orchard.2024.INTERNAL.STV.LiMiTED.720p.BluRay.x264-iKA.mkv")
        assertEquals("iKA", u16.releaseGroup)
        assertEquals("Moon Orchard", u16.title)
        assertEquals(2024, u16.year)
        assertEquals("720p", u16.quality)
        assertEquals("INTERNAL", u16.source)
        assertEquals("BluRay", u16.format)
        assertEquals("x264", u16.encoder)
        assertNull(u16.audioEncoder)
        assertEquals(".mkv", u16.extension)

        // 40. Metro.Archive.1974.RETAIL.REGRADE.4K.SDR.1080p.BluRay.x265-CtrlHD.mkv
        val u17 = MediaFilenameParser.parse("Metro.Archive.1974.RETAIL.REGRADE.4K.SDR.1080p.BluRay.x265-CtrlHD.mkv")
        assertEquals("CtrlHD", u17.releaseGroup)
        assertEquals("Metro Archive", u17.title)
        assertEquals(1974, u17.year)
        assertEquals("1080p", u17.quality)
        assertNull(u17.source)
        assertEquals("BluRay", u17.format)
        assertEquals("x265", u17.encoder)
        assertNull(u17.audioEncoder)
        assertEquals(".mkv", u17.extension)

        // 41. Silver.Pine.1995.WORKPRINT.PROPER.NTSC.DVDRip.XviD-OLD.avi
        val u18 = MediaFilenameParser.parse("Silver.Pine.1995.WORKPRINT.PROPER.NTSC.DVDRip.XviD-OLD.avi")
        assertEquals("OLD", u18.releaseGroup)
        assertEquals("Silver Pine", u18.title)
        assertEquals(1995, u18.year)
        assertNull(u18.quality)
        assertNull(u18.source)
        assertEquals("DVDRip", u18.format)
        assertEquals("XviD", u18.encoder)
        assertNull(u18.audioEncoder)
        assertEquals(".avi", u18.extension)

        // 42. Harbor.Fires.2004.PAL.COMPLETE.DVDR-iNTERNAL.iso
        val u19 = MediaFilenameParser.parse("Harbor.Fires.2004.PAL.COMPLETE.DVDR-iNTERNAL.iso")
        assertEquals("iNTERNAL", u19.releaseGroup)
        assertEquals("Harbor Fires", u19.title)
        assertEquals(2004, u19.year)
        assertNull(u19.quality)
        assertNull(u19.source)
        assertEquals("DVDR", u19.format)
        assertNull(u19.encoder)
        assertNull(u19.audioEncoder)
        assertEquals(".iso", u19.extension)

        // 43. Canyon.Run.2024.1080p.AV1.10bit.Opus.2.0-AV1R.mkv
        val u20 = MediaFilenameParser.parse("Canyon.Run.2024.1080p.AV1.10bit.Opus.2.0-AV1R.mkv")
        assertEquals("AV1R", u20.releaseGroup)
        assertEquals("Canyon Run", u20.title)
        assertEquals(2024, u20.year)
        assertEquals("1080p", u20.quality)
        assertNull(u20.source)
        assertNull(u20.format)
        assertEquals("10bit", u20.encoderExtras)
        assertEquals("AV1", u20.encoder)
        assertEquals("Opus.2.0", u20.audioEncoder)
        assertEquals(".mkv", u20.extension)

        // 44. North.Station.S02E04.1080p.WEB.H264-SUCCESSFULCRAB.mkv
        val u21 = MediaFilenameParser.parse("North.Station.S02E04.1080p.WEB.H264-SUCCESSFULCRAB.mkv")
        assertEquals("SUCCESSFULCRAB", u21.releaseGroup)
        assertEquals("North Station", u21.title)
        assertEquals(2, u21.season)
        assertEquals(4, u21.episodeNumber)
        assertEquals("04", u21.episodeNumberString)
        assertNull(u21.episodeName)
        assertEquals("1080p", u21.quality)
        assertNull(u21.source)
        assertEquals("WEB", u21.format)
        assertEquals("x264", u21.encoder)
        assertNull(u21.audioEncoder)
        assertEquals(".mkv", u21.extension)

        // 45. Salt.and.Ash.S01E01E02.720p.HDTV.x264-KILLERS.mkv
        val u22 = MediaFilenameParser.parse("Salt.and.Ash.S01E01E02.720p.HDTV.x264-KILLERS.mkv")
        assertEquals("KILLERS", u22.releaseGroup)
        assertEquals("Salt and Ash", u22.title)
        assertEquals(1, u22.season)
        assertEquals(1, u22.episodeNumber)
        assertEquals("01", u22.episodeNumberString)
        assertNull(u22.episodeName)
        assertEquals("720p", u22.quality)
        assertNull(u22.source)
        assertEquals("HDTV", u22.format)
        assertEquals("x264", u22.encoder)
        assertNull(u22.audioEncoder)
        assertEquals(".mkv", u22.extension)

        // 46. Civic.Code.S03E01.1080p.NF.WEB-DL.DDP5.1.H.264-NTb.mkv
        val u23 = MediaFilenameParser.parse("Civic.Code.S03E01.1080p.NF.WEB-DL.DDP5.1.H.264-NTb.mkv")
        assertEquals("NTb", u23.releaseGroup)
        assertEquals("Civic Code", u23.title)
        assertEquals(3, u23.season)
        assertEquals(1, u23.episodeNumber)
        assertEquals("01", u23.episodeNumberString)
        assertNull(u23.episodeName)
        assertEquals("1080p", u23.quality)
        assertEquals("NF", u23.source)
        assertEquals("WEB-DL", u23.format)
        assertEquals("x264", u23.encoder)
        assertEquals("DDP5.1", u23.audioEncoder)
        assertEquals(".mkv", u23.extension)

        // 47. Signal.Lost.S04E07.REPACK.1080p.MAX.WEB-DL.DDP5.1.H.264-NTb.mkv
        val u24 = MediaFilenameParser.parse("Signal.Lost.S04E07.REPACK.1080p.MAX.WEB-DL.DDP5.1.H.264-NTb.mkv")
        assertEquals("NTb", u24.releaseGroup)
        assertEquals("Signal Lost", u24.title)
        assertEquals(4, u24.season)
        assertEquals(7, u24.episodeNumber)
        assertEquals("07", u24.episodeNumberString)
        assertNull(u24.episodeName)
        assertEquals("1080p", u24.quality)
        assertEquals("MAX", u24.source)
        assertEquals("WEB-DL", u24.format)
        assertEquals("x264", u24.encoder)
        assertEquals("DDP5.1", u24.audioEncoder)
        assertEquals(".mkv", u24.extension)

        // 48. Harbor.Watch.2021.05.14.Late.Edition.720p.WEB.h264-CBFM.mkv
        val u25 = MediaFilenameParser.parse("Harbor.Watch.2021.05.14.Late.Edition.720p.WEB.h264-CBFM.mkv")
        assertEquals("CBFM", u25.releaseGroup)
        assertEquals("Harbor Watch", u25.title)
        assertEquals(2021, u25.year)
        assertEquals("720p", u25.quality)
        assertNull(u25.source)
        assertEquals("WEB", u25.format)
        assertEquals("x264", u25.encoder)
        assertNull(u25.audioEncoder)
        assertEquals(".mkv", u25.extension)

        // 49. The.Long.Winter.Part.3.1080p.ATVP.WEB-DL.DDP5.1.Atmos.H.264-FLUX.mkv
        val u26 = MediaFilenameParser.parse("The.Long.Winter.Part.3.1080p.ATVP.WEB-DL.DDP5.1.Atmos.H.264-FLUX.mkv")
        assertEquals("FLUX", u26.releaseGroup)
        assertEquals("The Long Winter Part 3", u26.title)
        assertEquals("1080p", u26.quality)
        assertEquals("ATVP", u26.source)
        assertEquals("WEB-DL", u26.format)
        assertEquals("x264", u26.encoder)
        assertEquals("DDP5.1.Atmos", u26.audioEncoder)
        assertEquals(".mkv", u26.extension)

        // 50. Night.Shift.S01E00.Pilot.Unaired.720p.PDTV.x264-W4F.mkv
        val u27 = MediaFilenameParser.parse("Night.Shift.S01E00.Pilot.Unaired.720p.PDTV.x264-W4F.mkv")
        assertEquals("W4F", u27.releaseGroup)
        assertEquals("Night Shift", u27.title)
        assertEquals(1, u27.season)
        assertEquals(0, u27.episodeNumber)
        assertEquals("00", u27.episodeNumberString)
        assertEquals("Pilot Unaired", u27.episodeName)
        assertEquals("720p", u27.quality)
        assertNull(u27.source)
        assertEquals("PDTV", u27.format)
        assertEquals("x264", u27.encoder)
        assertNull(u27.audioEncoder)
        assertEquals(".mkv", u27.extension)

        // 51. River.Bend.S05E12.INTERNAL.480p.x264-mSD.mkv
        val u28 = MediaFilenameParser.parse("River.Bend.S05E12.INTERNAL.480p.x264-mSD.mkv")
        assertEquals("mSD", u28.releaseGroup)
        assertEquals("River Bend", u28.title)
        assertEquals(5, u28.season)
        assertEquals(12, u28.episodeNumber)
        assertEquals("12", u28.episodeNumberString)
        assertEquals("INTERNAL", u28.source)
        assertEquals("x264", u28.encoder)
        assertNull(u28.audioEncoder)
        assertEquals(".mkv", u28.extension)

        // 52. Coastline.News.2026.02.18.1080p.IPTV.h264-DARKFLiX.ts
        val u29 = MediaFilenameParser.parse("Coastline.News.2026.02.18.1080p.IPTV.h264-DARKFLiX.ts")
        assertEquals("DARKFLiX", u29.releaseGroup)
        assertEquals("Coastline News", u29.title)
        assertEquals(2026, u29.year)
        assertEquals("1080p", u29.quality)
        assertEquals("IPTV", u29.source)
        assertEquals("x264", u29.encoder)
        assertNull(u29.audioEncoder)
        assertEquals(".ts", u29.extension)

        // 53. Autumn.Trials.S01E05.1080p.BluRay.x265.10bit.DDP5.1-QxR.mkv
        val u30 = MediaFilenameParser.parse("Autumn.Trials.S01E05.1080p.BluRay.x265.10bit.DDP5.1-QxR.mkv")
        assertEquals("QxR", u30.releaseGroup)
        assertEquals("Autumn Trials", u30.title)
        assertEquals(1, u30.season)
        assertEquals(5, u30.episodeNumber)
        assertEquals("05", u30.episodeNumberString)
        assertEquals("1080p", u30.quality)
        assertNull(u30.source)
        assertEquals("BluRay", u30.format)
        assertEquals("10bit", u30.encoderExtras)
        assertEquals("x265", u30.encoder)
        assertEquals("DDP5.1", u30.audioEncoder)
        assertEquals(".mkv", u30.extension)

        // 54. [SubsPlease] Starlight Courier - 01 (1080p) [A1B2C3D4].mkv
        val u31 = MediaFilenameParser.parse("[SubsPlease] Starlight Courier - 01 (1080p) [A1B2C3D4].mkv")
        assertEquals("SubsPlease", u31.releaseGroup)
        assertEquals("Starlight Courier", u31.title)
        assertEquals(1, u31.episodeNumber)
        assertEquals("01", u31.episodeNumberString)
        assertEquals("1080p", u31.quality)
        assertNull(u31.audioEncoder)
        assertEquals(".mkv", u31.extension)

        // 55. [Erai-raws] Kaze no Machi - 12 [1080p][HEVC][Multiple Subtitle][9F8E7D6C].mkv
        val u32 = MediaFilenameParser.parse("[Erai-raws] Kaze no Machi - 12 [1080p][HEVC][Multiple Subtitle][9F8E7D6C].mkv")
        assertEquals("Erai-raws", u32.releaseGroup)
        assertEquals("Kaze no Machi", u32.title)
        assertEquals(12, u32.episodeNumber)
        assertEquals("12", u32.episodeNumberString)
        assertEquals("1080p", u32.quality)
        assertEquals("x265", u32.encoder)
        assertEquals("Multiple Subtitle", u32.language)
        assertNull(u32.audioEncoder)
        assertEquals(".mkv", u32.extension)

        // 56. [Judas] Iron Lantern - S02E04 [1080p][HEVC x265 10bit][Dual-Audio][Multi-Subs].mkv
        val u33 = MediaFilenameParser.parse("[Judas] Iron Lantern - S02E04 [1080p][HEVC x265 10bit][Dual-Audio][Multi-Subs].mkv")
        assertEquals("Judas", u33.releaseGroup)
        assertEquals("Iron Lantern", u33.title)
        assertEquals(2, u33.season)
        assertEquals(4, u33.episodeNumber)
        assertEquals("04", u33.episodeNumberString)
        assertEquals("1080p", u33.quality)
        assertEquals("x265", u33.encoder)
        assertEquals("10bit", u33.encoderExtras)
        assertEquals("Dual-Audio", u33.language)
        assertNull(u33.audioEncoder)
        assertEquals(".mkv", u33.extension)

        // 57. [EMBER] Clockwork Garden - 01 [1080p] [HEVC WEBRip DDP].mkv
        val u34 = MediaFilenameParser.parse("[EMBER] Clockwork Garden - 01 [1080p] [HEVC WEBRip DDP].mkv")
        assertEquals("EMBER", u34.releaseGroup)
        assertEquals("Clockwork Garden", u34.title)
        assertEquals(1, u34.episodeNumber)
        assertEquals("01", u34.episodeNumberString)
        assertEquals("1080p", u34.quality)
        assertNull(u34.source)
        assertEquals("WEBRip", u34.format)
        assertEquals("x265", u34.encoder)
        assertEquals("DDP", u34.audioEncoder)
        assertEquals(".mkv", u34.extension)

        // 58. [Beatrice-Raws] Aoi Sora - 01 [BDRip 1920x1080 HEVC FLAC].mkv
        val u35 = MediaFilenameParser.parse("[Beatrice-Raws] Aoi Sora - 01 [BDRip 1920x1080 HEVC FLAC].mkv")
        assertEquals("Beatrice-Raws", u35.releaseGroup)
        assertEquals("Aoi Sora", u35.title)
        assertEquals(1, u35.episodeNumber)
        assertEquals("01", u35.episodeNumberString)
        assertEquals("1080p", u35.quality)
        assertNull(u35.source)
        assertEquals("BDRip", u35.format)
        assertEquals("x265", u35.encoder)
        assertEquals("FLAC", u35.audioEncoder)
        assertEquals(".mkv", u35.extension)

        // 59. [Commie] Paper Lanterns - 07v2 [BD 720p AAC] [3C4D5E6F].mkv
        val u36 = MediaFilenameParser.parse("[Commie] Paper Lanterns - 07v2 [BD 720p AAC] [3C4D5E6F].mkv")
        assertEquals("Commie", u36.releaseGroup)
        assertEquals("Paper Lanterns", u36.title)
        assertEquals(7, u36.episodeNumber)
        assertEquals("07", u36.episodeNumberString)
        assertEquals("720p", u36.quality)
        assertNull(u36.source)
        assertEquals("BD", u36.format)
        assertEquals("AAC", u36.audioEncoder)
        assertEquals(".mkv", u36.extension)

        // 60. [HorribleSubs] Glass Blade - 03 [720p].mkv
        val u37 = MediaFilenameParser.parse("[HorribleSubs] Glass Blade - 03 [720p].mkv")
        assertEquals("HorribleSubs", u37.releaseGroup)
        assertEquals("Glass Blade", u37.title)
        assertEquals(3, u37.episodeNumber)
        assertEquals("03", u37.episodeNumberString)
        assertEquals("720p", u37.quality)
        assertNull(u37.audioEncoder)
        assertEquals(".mkv", u37.extension)

        // 61. [Moozzi2] Crimson Harbor - OVA 01 (BD 1920x1080 x265-10Bit Flac).mkv
        val u38 = MediaFilenameParser.parse("[Moozzi2] Crimson Harbor - OVA 01 (BD 1920x1080 x265-10Bit Flac).mkv")
        assertEquals("Moozzi2", u38.releaseGroup)
        assertEquals("Crimson Harbor", u38.title)
        assertEquals(1, u38.episodeNumber)
        assertEquals("01", u38.episodeNumberString)
        assertEquals("1080p", u38.quality)
        assertNull(u38.source)
        assertEquals("BD", u38.format)
        assertEquals("10Bit", u38.encoderExtras)
        assertEquals("x265", u38.encoder)
        assertEquals("Flac", u38.audioEncoder)
        assertEquals(".mkv", u38.extension)

        // 62. [MTBB] Night Train to Kyoto - S01E09 [BD 1080p] [Hi10p FLAC] [D0E1F2A3].mkv
        val u39 = MediaFilenameParser.parse("[MTBB] Night Train to Kyoto - S01E09 [BD 1080p] [Hi10p FLAC] [D0E1F2A3].mkv")
        assertEquals("MTBB", u39.releaseGroup)
        assertEquals("Night Train to Kyoto", u39.title)
        assertEquals(1, u39.season)
        assertEquals(9, u39.episodeNumber)
        assertEquals("09", u39.episodeNumberString)
        assertEquals("1080p", u39.quality)
        assertNull(u39.source)
        assertEquals("BD", u39.format)
        assertEquals("Hi10p", u39.encoderExtras)
        assertEquals("FLAC", u39.audioEncoder)
        assertEquals(".mkv", u39.extension)

        // 63. [VCB-Studio] Silent Meadow [01][Ma10p_1080p][x265_flac_aac].mkv
        val u40 = MediaFilenameParser.parse("[VCB-Studio] Silent Meadow [01][Ma10p_1080p][x265_flac_aac].mkv")
        assertEquals("VCB-Studio", u40.releaseGroup)
        assertEquals("Silent Meadow", u40.title)
        assertEquals(1, u40.episodeNumber)
        assertEquals("01", u40.episodeNumberString)
        assertEquals("1080p", u40.quality)
        assertEquals("x265", u40.encoder)
        assertEquals("flac", u40.audioEncoder)
        assertEquals(".mkv", u40.extension)

        // 64. [Sokudo] Mirror Lake - 05 [1080p CR WEB-DL AVC EAC3] [Multi-Sub].mkv
        val u41 = MediaFilenameParser.parse("[Sokudo] Mirror Lake - 05 [1080p CR WEB-DL AVC EAC3] [Multi-Sub].mkv")
        assertEquals("Sokudo", u41.releaseGroup)
        assertEquals("Mirror Lake", u41.title)
        assertEquals(5, u41.episodeNumber)
        assertEquals("05", u41.episodeNumberString)
        assertEquals("1080p", u41.quality)
        assertEquals("CR", u41.source)
        assertEquals("WEB-DL", u41.format)
        assertEquals("x264", u41.encoder)
        assertEquals("Multi-Sub", u41.language)
        assertEquals("EAC3", u41.audioEncoder)
        assertEquals(".mkv", u41.extension)

        // 65. [DKB] Dawn Breakers - S01E11 [1080p][HEVC x265 10bit][Multi-Subs][Weekly].mkv
        val u42 = MediaFilenameParser.parse("[DKB] Dawn Breakers - S01E11 [1080p][HEVC x265 10bit][Multi-Subs][Weekly].mkv")
        assertEquals("DKB", u42.releaseGroup)
        assertEquals("Dawn Breakers", u42.title)
        assertEquals(1, u42.season)
        assertEquals(11, u42.episodeNumber)
        assertEquals("11", u42.episodeNumberString)
        assertEquals("1080p", u42.quality)
        assertEquals("x265", u42.encoder)
        assertEquals("10bit", u42.encoderExtras)
        assertEquals("Multi-Subs", u42.language)
        assertNull(u42.audioEncoder)
        assertEquals(".mkv", u42.extension)

        // 66. [Yameii] Skyward Drift - 02 [English Dub] [HIDIVE WEB-DL 1080p] [7B6A5C4D].mkv
        val u43 = MediaFilenameParser.parse("[Yameii] Skyward Drift - 02 [English Dub] [HIDIVE WEB-DL 1080p] [7B6A5C4D].mkv")
        assertEquals("Yameii", u43.releaseGroup)
        assertEquals("Skyward Drift", u43.title)
        assertEquals(2, u43.episodeNumber)
        assertEquals("02", u43.episodeNumberString)
        assertEquals("1080p", u43.quality)
        assertEquals("HIDIVE", u43.source)
        assertEquals("WEB-DL", u43.format)
        assertEquals("English Dub", u43.language)
        assertNull(u43.audioEncoder)
        assertEquals(".mkv", u43.extension)

        // 67. [ToonsHub] Shinkansen Zero - 04 [1080p BILI WEB-DL AAC] [ENG-SUB].mkv
        val u44 = MediaFilenameParser.parse("[ToonsHub] Shinkansen Zero - 04 [1080p BILI WEB-DL AAC] [ENG-SUB].mkv")
        assertEquals("ToonsHub", u44.releaseGroup)
        assertEquals("Shinkansen Zero", u44.title)
        assertEquals(4, u44.episodeNumber)
        assertEquals("04", u44.episodeNumberString)
        assertEquals("1080p", u44.quality)
        assertEquals("BILI", u44.source)
        assertEquals("WEB-DL", u44.format)
        assertEquals("ENG-SUB", u44.language)
        assertEquals("AAC", u44.audioEncoder)
        assertEquals(".mkv", u44.extension)

        // 68. [Kawaiika-Raws] Tsukimi - NCOP1 [BDRip 1080p HEVC FLAC].mkv
        val u45 = MediaFilenameParser.parse("[Kawaiika-Raws] Tsukimi - NCOP1 [BDRip 1080p HEVC FLAC].mkv")
        assertEquals("Kawaiika-Raws", u45.releaseGroup)
        assertEquals("Tsukimi - NCOP1", u45.title)
        assertEquals("1080p", u45.quality)
        assertNull(u45.source)
        assertEquals("BDRip", u45.format)
        assertEquals("x265", u45.encoder)
        assertEquals("FLAC", u45.audioEncoder)
        assertEquals(".mkv", u45.extension)

        // 69. [Golumpa] Echoes of Rain - 13 [END] [FuniDub 1080p x264 AAC] [E4F3A2B1].mkv
        val u46 = MediaFilenameParser.parse("[Golumpa] Echoes of Rain - 13 [END] [FuniDub 1080p x264 AAC] [E4F3A2B1].mkv")
        assertEquals("Golumpa", u46.releaseGroup)
        assertEquals("Echoes of Rain", u46.title)
        assertEquals(13, u46.episodeNumber)
        assertEquals("13", u46.episodeNumberString)
        assertEquals("1080p", u46.quality)
        assertEquals("x264", u46.encoder)
        assertEquals("FuniDub", u46.language)
        assertEquals("AAC", u46.audioEncoder)
        assertEquals(".mkv", u46.extension)

        // 70. [Reaktor] Forgotten Citadel (Movie 2021) [1080p][x265][10-bit][Dual-Audio].mkv
        val u47 = MediaFilenameParser.parse("[Reaktor] Forgotten Citadel (Movie 2021) [1080p][x265][10-bit][Dual-Audio].mkv")
        assertEquals("Reaktor", u47.releaseGroup)
        assertEquals("Forgotten Citadel", u47.title)
        assertEquals(2021, u47.year)
        assertEquals("1080p", u47.quality)
        assertEquals("x265", u47.encoder)
        assertEquals("10-bit", u47.encoderExtras)
        assertEquals("Dual-Audio", u47.language)
        assertNull(u47.audioEncoder)
        assertEquals(".mkv", u47.extension)

        // 71. [Coalgirls] Amber_Sky_01_(1280x720_Blu-ray_FLAC)_[1234ABCD].mkv
        val u48 = MediaFilenameParser.parse("[Coalgirls] Amber_Sky_01_(1280x720_Blu-ray_FLAC)_[1234ABCD].mkv")
        assertEquals("Coalgirls", u48.releaseGroup)
        assertEquals("Amber Sky", u48.title)
        assertEquals(1, u48.episodeNumber)
        assertEquals("01", u48.episodeNumberString)
        assertEquals("720p", u48.quality)
        assertNull(u48.source)
        assertEquals("Blu-ray", u48.format)
        assertEquals("FLAC", u48.audioEncoder)
        assertEquals(".mkv", u48.extension)

        // 72. Amber.Sky.S01E01.1080p.CR.WEB-DL.DUAL.DDP2.0.H.264-VARYG.mkv
        val u49 = MediaFilenameParser.parse("Amber.Sky.S01E01.1080p.CR.WEB-DL.DUAL.DDP2.0.H.264-VARYG.mkv")
        assertEquals("VARYG", u49.releaseGroup)
        assertEquals("Amber Sky", u49.title)
        assertEquals(1, u49.season)
        assertEquals(1, u49.episodeNumber)
        assertEquals("01", u49.episodeNumberString)
        assertEquals("1080p", u49.quality)
        assertEquals("CR", u49.source)
        assertEquals("WEB-DL", u49.format)
        assertEquals("x264", u49.encoder)
        assertEquals("DUAL", u49.language)
        assertEquals("DDP2.0", u49.audioEncoder)
        assertEquals(".mkv", u49.extension)

        // 73. Kaze.no.Machi.2024.1080p.BluRay.REMUX.AVC.FLAC.2.0-BDRemux.mkv
        val u50 = MediaFilenameParser.parse("Kaze.no.Machi.2024.1080p.BluRay.REMUX.AVC.FLAC.2.0-BDRemux.mkv")
        assertEquals("BDRemux", u50.releaseGroup)
        assertEquals("Kaze no Machi", u50.title)
        assertEquals(2024, u50.year)
        assertEquals("1080p", u50.quality)
        assertNull(u50.source)
        assertEquals("REMUX", u50.format)
        assertEquals("x264", u50.encoder)
        assertEquals("FLAC.2.0", u50.audioEncoder)
        assertEquals(".mkv", u50.extension)

        // 74. Silent.Meadow.The.Movie.2023.2160p.UHD.BluRay.x265.HDR.DTS-HD.MA.5.1.DUAL-LoRD.mkv
        val u51 = MediaFilenameParser.parse("Silent.Meadow.The.Movie.2023.2160p.UHD.BluRay.x265.HDR.DTS-HD.MA.5.1.DUAL-LoRD.mkv")
        assertEquals("LoRD", u51.releaseGroup)
        assertEquals("Silent Meadow The Movie", u51.title)
        assertEquals(2023, u51.year)
        assertEquals("2160p", u51.quality)
        assertNull(u51.source)
        assertEquals("BluRay", u51.format)
        assertEquals("HDR", u51.encoderExtras)
        assertEquals("x265", u51.encoder)
        assertEquals("DUAL", u51.language)
        assertEquals("DTS-HD.MA.5.1", u51.audioEncoder)
        assertEquals(".mkv", u51.extension)

        // 75. The Hunger Games Sunrise on the Reaping 2026 1080p WEB-DL HEVC x265 5.1 BONE.mkv
        val fHungerGames = MediaFilenameParser.parse("The Hunger Games Sunrise on the Reaping 2026 1080p WEB-DL HEVC x265 5.1 BONE.mkv")
        assertEquals("BONE", fHungerGames.releaseGroup)
        assertEquals("The Hunger Games Sunrise on the Reaping", fHungerGames.title)
        assertEquals(2026, fHungerGames.year)
        assertEquals("1080p", fHungerGames.quality)
        assertNull(fHungerGames.source)
        assertEquals("WEB-DL", fHungerGames.format)
        assertEquals("x265", fHungerGames.encoder)
        assertEquals("5.1", fHungerGames.audioEncoder)
        assertEquals(".mkv", fHungerGames.extension)

        // 76. Dynamic release group test with another group name
        val fHungerGamesOtherGroup = MediaFilenameParser.parse("The Hunger Games Sunrise on the Reaping 2026 1080p WEB-DL HEVC x265 5.1 OTHERGROUP.mkv")
        assertEquals("OTHERGROUP", fHungerGamesOtherGroup.releaseGroup)
        assertEquals("The Hunger Games Sunrise on the Reaping", fHungerGamesOtherGroup.title)
    }

    @Test
    fun testConditionalBracketRendering() {
        val metadata = MediaFilenameMetadata(
            releaseGroup = "Erai-raws",
            title = "Test Show",
            quality = "1080p",
            source = "CR",
            encoder = "x265",
            language = null,
            extension = ".mkv"
        )
        val formattedSingleEmpty = MediaFilenameFormatter.formatCompletedFilename(
            template = "[{RELEASE_GROUP}] {TITLE} [{LANGUAGE}]",
            metadata = metadata,
            mediaType = MediaType.ANIME,
            useDotsInsteadOfSpaces = false
        )
        assertEquals("[Erai-raws] Test Show.mkv", formattedSingleEmpty)

        val formattedPartialEmpty = MediaFilenameFormatter.formatCompletedFilename(
            template = "[{RELEASE_GROUP}] {TITLE} [{QUALITY} {SOURCE} {FORMAT} {ENCODER}]",
            metadata = metadata,
            mediaType = MediaType.ANIME,
            useDotsInsteadOfSpaces = false
        )
        assertEquals("[Erai-raws] Test Show [1080p CR HEVC].mkv", formattedPartialEmpty)
    }

    @Test
    fun testResolutionBasedQualityParsing() {
        val f1080 = MediaFilenameParser.parse("Show.1920x1080.WEB-DL.x264.mkv")
        assertEquals("1080p", f1080.quality)

        val f2160 = MediaFilenameParser.parse("Movie.2026.3840x2160.WEBRip.x265.mkv")
        assertEquals("2160p", f2160.quality)

        val f720 = MediaFilenameParser.parse("Show.S01E01.1280x720.mkv")
        assertEquals("720p", f720.quality)
    }

    @Test
    fun testDefaultsAndFormatting() {
        val parsedAnime = MediaFilenameParser.parse("[Erai-raws] Black Clover 2nd Season - 01 [1080p CR WEBRip HEVC AAC][MultiSub][349D6184].mkv")
        val formattedAnime = MediaFilenameFormatter.formatCompletedFilename(
            template = "[{RELEASE_GROUP}] {TITLE_ROMAJI_SHORT} - {EPISODE_NUMBER} [{QUALITY} {SOURCE} {FORMAT} {ENCODER}]",
            metadata = parsedAnime,
            mediaType = MediaType.ANIME,
            useDotsInsteadOfSpaces = false,
            dbTitleRomaji = "Black Clover 2nd Season",
            dbEpisodeNumber = 1
        )
        assertEquals("[Erai-raws] Black Clover 2nd Season - 01 [1080p CR WEBRip HEVC].mkv", formattedAnime)

        val parsedTv = MediaFilenameParser.parse("Dreamland.2026.S01E01.Terrence.1080p.CR.WEB-DL.JPN.AAC2.0.H.264.MSubs-ToonsHub.mkv")
        val formattedTv = MediaFilenameFormatter.formatCompletedFilename(
            template = "{TITLE_SHORT}.{SEASON_EPISODE_SLUG}.{QUALITY}.{SOURCE}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            metadata = parsedTv,
            mediaType = MediaType.TV,
            useDotsInsteadOfSpaces = true,
            dbTitle = "Dreamland",
            dbSeason = 1,
            dbEpisodeNumber = 1
        )
        assertEquals("Dreamland.S01E01.1080p.CR.WEB-DL.x264-ToonsHub.mkv", formattedTv)

        val parsedMovie = MediaFilenameParser.parse("Ray.Gunn.2026.1080p.WEBRip.10Bit.DDP5.1.x265-NeoNoir.mkv")
        val formattedMovie = MediaFilenameFormatter.formatCompletedFilename(
            template = "{TITLE_SHORT}.{QUALITY}.{SOURCE}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            metadata = parsedMovie,
            mediaType = MediaType.MOVIE,
            useDotsInsteadOfSpaces = true,
            dbTitle = "Ray Gunn"
        )
        assertEquals("Ray.Gunn.1080p.WEBRip.x265-NeoNoir.mkv", formattedMovie)

        val parsedHungerGames = MediaFilenameParser.parse("The Hunger Games Sunrise on the Reaping 2026 1080p WEB-DL HEVC x265 5.1 BONE.mkv")
        val formattedHungerGames = MediaFilenameFormatter.formatCompletedFilename(
            template = "{TITLE}.{YEAR}.{QUALITY}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            metadata = parsedHungerGames,
            mediaType = MediaType.MOVIE,
            useDotsInsteadOfSpaces = true,
            dbTitle = "The Hunger Games Sunrise on the Reaping"
        )
        assertEquals("The.Hunger.Games.Sunrise.on.the.Reaping.2026.1080p.WEB-DL.x265-BONE.mkv", formattedHungerGames)
    }

    @Test
    fun testUnknownReleaseGroupFallback() {
        val parsed = MediaFilenameParser.parse("SomeShow.S01E01.1080p.mkv")
        val formatted = MediaFilenameFormatter.formatCompletedFilename(
            template = "{TITLE_SHORT}.{SEASON_EPISODE_SLUG}.{QUALITY}-{RELEASE_GROUP}",
            metadata = parsed,
            mediaType = MediaType.TV,
            useDotsInsteadOfSpaces = true,
            dbTitle = "Some Show",
            dbSeason = 1,
            dbEpisodeNumber = 1
        )
        assertEquals("Some.Show.S01E01.1080p-Unknown.mkv", formatted)
    }

    @Test
    fun testTitleEllipsedFormatting() {
        val metadata = MediaFilenameParser.parse("Movie.2026.1080p.WEB-DL.x265-BONE.mkv")

        // 1. Short title, total length <= 127 -> no ellipsis added
        val shortTitle = "The Hunger Games"
        val formattedShort = MediaFilenameFormatter.formatCompletedFilename(
            template = "{TITLE_ELLIPSED}.{YEAR}.{QUALITY}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            metadata = metadata,
            mediaType = MediaType.MOVIE,
            useDotsInsteadOfSpaces = true,
            dbTitle = shortTitle
        )
        assertEquals("The.Hunger.Games.2026.1080p.WEB-DL.x265-BONE.mkv", formattedShort)
        assert(formattedShort.length <= 127)

        // 2. Extremely long title, total length > 127 -> shortened title with dots, total length <= 127
        val longTitle = "The Hunger Games Sunrise on the Reaping Extremely Long Title That Exceeds The Maximum Allowed Characters Limit For Post Processing File Naming Standard Example Test Case Title Name"
        val formattedLong = MediaFilenameFormatter.formatCompletedFilename(
            template = "{TITLE_ELLIPSED}.{YEAR}.{QUALITY}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            metadata = metadata,
            mediaType = MediaType.MOVIE,
            useDotsInsteadOfSpaces = true,
            dbTitle = longTitle
        )
        assert(formattedLong.length <= 127)
        assert(formattedLong.contains("…"))

        // 3. Extremely long romaji title with TITLE_ROMAJI_ELLIPSED
        val longRomaji = "Tensei Shita Daiseijo wa Seijo de Aru Koto wo Hitakakusu Extremely Long Romaji Title Name That Exceeds The Maximum Allowed Characters Limit For Post Processing File Naming Standard"
        val formattedRomaji = MediaFilenameFormatter.formatCompletedFilename(
            template = "[{RELEASE_GROUP}] {TITLE_ROMAJI_ELLIPSED} - {EPISODE_NUMBER} [{QUALITY} {SOURCE} {FORMAT} {ENCODER}]",
            metadata = metadata,
            mediaType = MediaType.ANIME,
            useDotsInsteadOfSpaces = false,
            dbTitleRomaji = longRomaji
        )
        assert(formattedRomaji.length <= 127)
        assert(formattedRomaji.contains("…"))
    }
}
