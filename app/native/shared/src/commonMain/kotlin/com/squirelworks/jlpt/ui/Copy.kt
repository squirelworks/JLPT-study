package com.squirelworks.jlpt.ui

/** The notice from the repository README. Shown on the first run and on About, and nowhere else. */
const val DISCLAIMER =
    "There is no official JLPT list. These pages use Jonathan Waller's non-cumulative lists from Tanos.co.uk (CC BY)."

/** Same wording as ATTRIBUTION.txt in the language release zips. */
const val SOURCE_CREDIT =
    "Source lists: Jonathan Waller, https://www.tanos.co.uk/jlpt/ . " +
        "Licensed by the author under Creative Commons \"BY\" (\"Use my data!\", " +
        "http://www.tanos.co.uk/jlpt/sharing/, archived: " +
        "https://web.archive.org/web/20111014034403/http://www.tanos.co.uk/jlpt/sharing/ ). " +
        "The author states only \"BY\", without a version number; 3.0 was the current version " +
        "when the page was last updated in October 2011."

const val GLOSS_NOTE =
    "The English glosses are reproduced as published by Tanos; " +
        "the source of those glosses is not stated by the author."

const val OUR_LICENCE =
    "Our own additions (translations, errata, numbering, PDFs, layout) are licensed under " +
        "Creative Commons Attribution 4.0 International (CC BY 4.0), " +
        "https://creativecommons.org/licenses/by/4.0/ ."

const val CREDIT_LINE =
    "Credit Jonathan Waller for the source lists and this project for our additions."

const val MARK_STAR = "*  An error in the Tanos source list, kept as published, or a review note."
const val MARK_FILLED = "†  A cell Tanos left empty or unusable. The text was supplied by this project; please check it."
const val MARK_TRANSLATION = "‡  The Tanos English gloss is wrong. This translation follows the Japanese meaning."
const val MARK_RESERVED = "+  is reserved for an error in our own translation. Nothing is marked with it yet."

const val OFFLINE_NOTE =
    "This app works offline. It has no account, no network use, and no analytics. Progress stays on this device."

const val FONT_NOTE =
    "Android uses the system fonts. Each run of text carries a language tag " +
        "(Japanese ja, Simplified Chinese zh-Hans, Traditional Chinese (Taiwan) zh-Hant-TW, Korean ko, " +
        "and the gloss language for everything else) so Han characters take that region's shapes. " +
        "The desktop build ships Noto Sans, Noto Sans Arabic, Noto Sans Devanagari, and Noto Sans CJK JP, SC, TC, and KR, " +
        "under the SIL Open Font License 1.1. See THIRD-PARTY.md."

const val REFERENCES_NOTE =
    "These sources are linked, not copied into the app as their original pages. " +
        "Opening one uses the system browser. This app still has no internet permission of its own."
