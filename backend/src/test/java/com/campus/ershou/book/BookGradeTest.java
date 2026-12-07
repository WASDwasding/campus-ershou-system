package com.campus.ershou.book;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BookGradeTest {

    @Test
    void defectPullsTheGradeDownToTheWorseBand() {
        assertThat(BookGrade.worse("A", BookGrade.floor("FOLDED_CORNER"))).isEqualTo("B");
        assertThat(BookGrade.worse("C", BookGrade.floor("MISSING_PAGE"))).isEqualTo("D");
        assertThat(BookGrade.worse("E", BookGrade.floor("STAIN"))).isEqualTo("E");
        assertThat(BookGrade.conditionCode("A")).isEqualTo("LIKE_NEW");
        assertThat(BookGrade.conditionCode("E")).isEqualTo("POOR");
        assertThat(BookGrade.band("B")).containsExactly(800, 2000);
        assertThat(BookGrade.disclaimer(BookGrade.SELLER_REPORTED)).isEqualTo("以下为卖家自报的成色");
    }
}
