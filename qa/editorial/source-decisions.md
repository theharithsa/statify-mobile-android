# Evening wisdom source decisions

The 11 seed cards use seven original explanations and four revisions from the same author for Japji, Gita, Jain and Psalm 30. A separate AI review pass was completed by that author. Independent community review is still needed before public release. The source fixtures contain the selected words alone. An ellipsis on the card marks omitted text at an excerpt boundary. Automatic checks use exact Unicode and punctuation, including the line break in the Upanishads.

| Card | Edition and decision |
|---|---|
| Upanishads | Use the [1904 title-page epigraph](https://archive.org/download/selectionsupanis00xxxxuoft/selectionsupanis00xxxxuoft.pdf#page=5). Keep the printed break before the second capital *From*. The ellipsis marks the omitted third line. The [preface](https://archive.org/download/selectionsupanis00xxxxuoft/selectionsupanis00xxxxuoft.pdf#page=7) credits Röer for the Brihadaranyaka translation. |
| Bhagavad Gita | The [1909 first edition, p. 130](https://archive.org/download/in.ernet.dli.2015.386852/2015.386852.Srimad-Bhagavad.pdf#page=139) has commas after both *wind* and *flicker*. Use the full verse with its inner quotation marks. |
| Sikh | Retain [Macauliffe’s 1909 Japji XXI](https://en.wikisource.org/wiki/The_Sikh_Religion/Volume_1/Japji#:~:text=But%20he%20who%20heareth). The excerpt omits the leading *But* and preserves capital *Shall* and the full stop. The [1914 Field reprint](https://en.wikisource.org/wiki/The_Religion_of_the_Sikhs/Chapter_4#:~:text=But%20he%20who%20heareth) ends the second line with a comma. |
| Jain | The [clearer scan of Jaini, p. 117, sūtra 21](https://archive.org/download/in.ernet.dli.2015.484769/2015.484769.The-sacred.pdf#page=137) shows a period after the *i*, a space before the comma in **i.e ,**, and a final period. The [title page](https://archive.org/download/in.ernet.dli.2015.484769/2015.484769.The-sacred.pdf#page=5) credits J. L. Jaini. The [publisher’s note](https://archive.org/download/in.ernet.dli.2015.484769/2015.484769.The-sacred.pdf#page=8) is dated 1920. This scan supersedes the earlier transcription. |

Run `python3 scripts/verify_wisdom.py --self-test` to check the cards against the local fixtures. Changing any source fixture requires fresh comparison against its linked edition. Explanations and suitability for publication need separate review.
