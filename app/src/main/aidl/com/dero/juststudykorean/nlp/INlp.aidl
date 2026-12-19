// D021-17: the :nlp process (NlpService), Kiwi and the meaning model out of the app's own process. Not exported.
package com.dero.juststudykorean.nlp;

interface INlp {
    /** Bits: 1 Kiwi ready, 2 Kiwi failed, 4 meaning model loaded, 8 meaning model failed. */
    int state();

    /** Start loading in the background (nothing waits for them). */
    oneway void warmKiwi();
    oneway void warmMeaning();

    /** Kiwi's readings of the word at [start, end): "lemma\u001fkind\u001firregular" joined by "\u001e"; "" while Kiwi loads. */
    String readings(String text, int start, int end);

    /** The vectors of [texts], dims floats each, one after the other; loads the model first if needed; null if it failed. */
    float[] embed(in String[] texts, int dims);
}
