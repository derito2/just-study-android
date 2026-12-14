package com.dero.juststudykorean.kiwi;

import kr.pe.bab2min.Kiwi;

/**
 * 0.21.0 PR C, part 1 (Kiwi PoC): the dictionary form of the word at [start, end) of an analyzed sentence. A verb or
 * adjective is its stem + 다 (추워요 -> 춥/VA-I -> 춥다); a noun + 하/되 suffix or + verb is one verb (공부했어요 -> 공부하다,
 * 배고파요 -> 배고프다; 잘해요 -> 잘하다; 선생님한테 -> 선생님, but 학생들이 -> 학생); a noun with a particle or the copula is the noun (학교에서 -> 학교). Null if the word has none.
 * Plain Java so the same code runs on the phone (androidTest) and on the Mac (the Kiwi jar).
 */
public final class KiwiLemma {
    private KiwiLemma() {}

    private static boolean nounLike(int tag) {
        return tag == Kiwi.POSTag.nng || tag == Kiwi.POSTag.nnp || tag == Kiwi.POSTag.nnb || tag == Kiwi.POSTag.np
            || tag == Kiwi.POSTag.nr || tag == Kiwi.POSTag.xr;
    }

    private static boolean verbLike(int tag) {
        return tag == Kiwi.POSTag.vv || tag == Kiwi.POSTag.va || tag == Kiwi.POSTag.vx || tag == Kiwi.POSTag.vcn;
    }

    public static String of(Kiwi.Token[] tokens, int start, int end) {
        for (int i = 0; i < tokens.length; i++) {
            Kiwi.Token t = tokens[i];
            if (t.position < start || t.position >= end) continue;
            int tag = t.tag & 0x7F; // the high bit only marks an irregular stem (VV-I)
            Kiwi.Token next = i + 1 < tokens.length && tokens[i + 1].position < end ? tokens[i + 1] : null;
            int nt = next == null ? -1 : next.tag & 0x7F;
            if (nounLike(tag) || tag == Kiwi.POSTag.mag) {
                if (nt == Kiwi.POSTag.xsv || nt == Kiwi.POSTag.xsa) return t.form + next.form + "다"; // 공부했어요, 잘해요
                if (tag == Kiwi.POSTag.mag) return t.form;
                if (nt == Kiwi.POSTag.vv || nt == Kiwi.POSTag.va) return t.form + next.form + "다"; // 배고파요
                if (nt == Kiwi.POSTag.xsn && !next.form.equals("들")) return t.form + next.form; // 선생님, not the plural
                return t.form;
            }
            if (verbLike(tag)) return t.form + "다";
        }
        return null;
    }
}
