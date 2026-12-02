package com.tvkanallari.app;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class ChannelCoreTest {
    private Channel ch(long id, String name, Integer number) { return new Channel(id, name, number, null); }
    private ChannelDocument doc(Channel... rows) { return new ChannelDocument("Test TV", "file", "2026-12-02T09:00:00Z", Arrays.asList(rows)); }
    private List<Long> ids(ChannelDocument doc) { ArrayList<Long> ids = new ArrayList<>(); for (Channel c : doc.channels) ids.add(c.id); return ids; }

    @Test public void desktopSnapshotAndTargetOrderAreImported() throws Exception {
        ChannelDocument doc = ChannelCodec.parse("{\"device\":\"TV\",\"readAt\":\"date\",\"channels\":[{\"id\":10,\"name\":\"A HD\",\"number\":4},{\"id\":20,\"name\":\"B\",\"number\":8}],\"order\":[20,10]}");
        assertEquals(Arrays.asList(20L, 10L), ids(doc));
        assertEquals(Integer.valueOf(8), doc.channels.get(0).number);
    }
    @Test public void jsonRoundTripPreservesDesiredOrderAndOriginalNumbers() throws Exception {
        ChannelDocument original = doc(ch(3, "TRT 1 HD", 9), ch(2, "Cinema", 5));
        ChannelDocument actual = ChannelCodec.parse(ChannelCodec.json(original));
        assertEquals(ids(original), ids(actual)); assertEquals(Integer.valueOf(9), actual.channels.get(0).number);
    }
    @Test public void csvRoundTripSupportsQuotesSeparatorsAndNewlines() throws Exception {
        ChannelDocument original = doc(ch(7, "News; \"World\"\nHD", 2), new Channel(9, "Cinema", 12, true));
        ChannelDocument actual = ChannelCodec.parse(ChannelCodec.csv(original));
        assertEquals(original.channels.get(0).name, actual.channels.get(0).name);
        assertEquals(ids(original), ids(actual)); assertEquals(Boolean.TRUE, actual.channels.get(1).scrambled);
    }
    @Test public void desktopCsvBackupHeaderIsSupported() throws Exception {
        ChannelDocument actual = ChannelCodec.parse("\uFEFFsira;mevcut_numara;kanal_adi;kanal_id;numara_kaynagi\n1;12;TRT 1;4504;exact\n");
        assertEquals(4504, actual.channels.get(0).id); assertEquals(Integer.valueOf(12), actual.channels.get(0).number);
    }
    @Test public void unknownNumbersRemainUnknown() throws Exception {
        ChannelDocument actual = ChannelCodec.parse("{\"channels\":[{\"id\":1,\"name\":\"Unknown\",\"number\":null}]}");
        assertNull(actual.channels.get(0).number);
        assertThrows(IllegalArgumentException.class, () -> new MovePlan(actual));
    }
    @Test public void malformedOrderAndDuplicateIdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("{\"channels\":[{\"id\":1,\"name\":\"A\"},{\"id\":1,\"name\":\"B\"}]}"));
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("{\"channels\":[{\"id\":1,\"name\":\"A\"}],\"order\":[2]}"));
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("{\"channels\":[{\"id\":1,\"name\":\"A\"}],\"order\":[]}"));
    }
    @Test public void fractionalIdsAndNumbersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("{\"channels\":[{\"id\":1.5,\"name\":\"A\"}]}"));
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("{\"channels\":[{\"id\":1,\"name\":\"A\",\"number\":1.2}]}"));
    }
    @Test public void brokenCsvIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("name,id\n\"unfinished,1"));
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("name,id\n\"A\"extra,1"));
    }
    @Test public void emptyOrOversizedChannelListsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChannelCodec.parse("{\"channels\":[]}"));
        ArrayList<Channel> rows = new ArrayList<>(); for (int i = 0; i <= 10000; i++) rows.add(ch(i, "A", i));
        assertThrows(IllegalArgumentException.class, () -> new ChannelDocument("", "", "", rows));
    }
    @Test public void movingUndoRedoAndNewBranchWork() {
        ChannelEditor editor = new ChannelEditor(); editor.load(doc(ch(1,"A",1),ch(2,"B",2),ch(3,"C",3)));
        editor.move(2,0); assertEquals(Arrays.asList(3L,1L,2L), ids(editor.document()));
        editor.undo(); assertEquals(Arrays.asList(1L,2L,3L), ids(editor.document()));
        editor.redo(); assertEquals(Arrays.asList(3L,1L,2L), ids(editor.document()));
        editor.undo(); editor.move(0,1); assertFalse(editor.canRedo());
    }
    @Test public void hdSortingIsStableAndDoesNotMatchWordsContainingHd() {
        ChannelEditor editor = new ChannelEditor(); editor.load(doc(ch(1,"SD",1),ch(2,"World HD",2),ch(3,"UHD Cinema",3),ch(4,"Birthdays",4)));
        editor.sort(true, Locale.ENGLISH); assertEquals(Arrays.asList(2L,3L,1L,4L), ids(editor.document()));
    }
    @Test public void planPreservesGapsAndReachesRequestedOrder() {
        ChannelDocument document = doc(ch(3,"C",22),ch(1,"A",4),ch(2,"B",9));
        MovePlan plan = new MovePlan(document); MovePlan.Move move = plan.next(); assertNotNull(move);
        assertEquals(4, move.number); plan.commit(move); assertNull(plan.next());
        assertEquals(Integer.valueOf(4), plan.current().get(0).number);
    }
    @Test public void duplicateNumbersPreventTvWriting() {
        assertThrows(IllegalArgumentException.class, () -> new MovePlan(doc(ch(1,"A",1),ch(2,"B",1))));
    }
    @Test public void randomPlansAlwaysReachTargetWithoutChangingChannelSet() {
        Random random = new Random(412);
        for (int round = 0; round < 200; round++) {
            ArrayList<Channel> target = new ArrayList<>(); for (int i = 1; i <= 30; i++) target.add(ch(i,"C"+i,i*3));
            Collections.shuffle(target, random);
            MovePlan plan = new MovePlan(new ChannelDocument("TV","file","",target)); int steps = 0;
            for (MovePlan.Move move = plan.next(); move != null; move = plan.next()) { plan.commit(move); assertTrue(++steps <= target.size()); }
            for (int i = 0; i < target.size(); i++) assertEquals(target.get(i).id, plan.current().get(i).id);
        }
    }
}
