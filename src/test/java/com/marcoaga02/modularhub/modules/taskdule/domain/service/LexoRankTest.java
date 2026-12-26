package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskConstants;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LexoRankTest {

    private final LexoRank ranks = new LexoRank(2, 36, 4);

    @Nested
    class Initial {

        @Test
        void initial_shouldReturnTheStepWithTheFixedWidth() {
            assertThat(ranks.initial()).isEqualTo("10");
        }

        @Test
        void initial_shouldUseTheTaskParameters() {
            LexoRank taskRanks = new LexoRank(TaskConstants.RANK_WIDTH, TaskConstants.RANK_STEP,
                    TaskConstants.RANK_MAX_LENGTH);

            assertThat(taskRanks.initial()).isEqualTo("001000");
        }
    }

    @Nested
    class After {

        @Test
        void after_shouldAddTheStep_whenThereIsRoomInTheFixedWidth() {
            assertThat(ranks.after("10")).isEqualTo("20");
        }

        @Test
        void after_shouldAddTheStepToTheFixedWidthPrefix_whenTheRankIsLonger() {
            assertThat(ranks.after("1zi")).isEqualTo("2z");
        }

        @Test
        void after_shouldReturnTheLastPossibleRankOfTheWidth_whenTheStepJustFits() {
            assertThat(ranks.after("y0")).isEqualTo("z0");
        }

        @Test
        void after_shouldGoBetweenTheRankAndTheEnd_whenTheStepDoesNotFit() {
            assertThat(ranks.after("z0")).isEqualTo("zi");
        }

        @Test
        void after_shouldGrowTheLength_whenTheFixedWidthIsFull() {
            assertThat(ranks.after("zz")).isEqualTo("zzi");
        }

        @Test
        void after_shouldAlwaysFollowTheGivenRank() {
            List<String> sequence = new ArrayList<>(List.of(ranks.initial()));
            for (int i = 0; i < 60; i++) {
                sequence.add(ranks.after(sequence.getLast()));
            }

            assertThat(sequence).isSorted().doesNotHaveDuplicates();
        }
    }

    @Nested
    class Between {

        @ParameterizedTest
        @CsvSource({
                "10, 20, 1i",
                "10, 12, 11",
                "10, 11, 10i",
                "10i, 11, 10r",
                "10, 10i, 109",
                "1, 2, 1i",
                "10, 1001, 1000i"
        })
        void between_shouldReturnTheMiddleRank(String lower, String upper, String expected) {
            assertThat(ranks.between(lower, upper)).isEqualTo(expected);
        }

        @Test
        void between_shouldStartFromZero_whenThereIsNoLowerRank() {
            assertThat(ranks.between(null, "10")).isEqualTo("0i");
        }

        @Test
        void between_shouldGrowTheLength_whenThereIsNoRoomBeforeTheFirstRank() {
            assertThat(ranks.between(null, "01")).isEqualTo("00i");
        }

        @Test
        void between_shouldGoUpToTheEnd_whenThereIsNoUpperRank() {
            assertThat(ranks.between("10", null)).isEqualTo("ii");
        }

        @Test
        void between_shouldReturnTheMiddleOfTheWholeRange_whenThereAreNoRanks() {
            assertThat(ranks.between(null, null)).isEqualTo("i0");
        }

        @Test
        void between_shouldAlwaysStayBetweenTheBounds_whenInsertingRepeatedlyAfterTheLowerRank() {
            String upper = "11";
            List<String> inserted = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                upper = ranks.between("10", upper);
                inserted.add(upper);
            }

            assertThat(inserted).isSortedAccordingTo((a, b) -> b.compareTo(a)).doesNotHaveDuplicates()
                    .allSatisfy(rank -> assertThat(rank).isGreaterThan("10").isLessThan("11"));
        }

        @ParameterizedTest
        @CsvSource({"20, 10", "10, 10", "10, 100"})
        void between_shouldThrowIllegalArgumentException_whenTheLowerRankDoesNotPrecedeTheUpperRank(String lower,
                                                                                                    String upper) {
            assertThatThrownBy(() -> ranks.between(lower, upper)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class NeedsRebalance {

        @Test
        void needsRebalance_shouldReturnFalse_whenTheRankIsAsLongAsTheMaximum() {
            assertThat(ranks.needsRebalance("1234")).isFalse();
        }

        @Test
        void needsRebalance_shouldReturnTrue_whenTheRankIsLongerThanTheMaximum() {
            assertThat(ranks.needsRebalance("12345")).isTrue();
        }
    }

    @Nested
    class Rebalance {

        @Test
        void rebalance_shouldSpaceTheRanksByTheStep_whenTheyFit() {
            assertThat(ranks.rebalance(3)).containsExactly("10", "20", "30");
        }

        @Test
        void rebalance_shouldSpreadTheRanksEvenly_whenTheStepIsTooLarge() {
            assertThat(ranks.rebalance(40)).hasSize(40)
                    .startsWith("0v", "1q")
                    .endsWith("yg")
                    .isSorted()
                    .doesNotHaveDuplicates();
        }

        @Test
        void rebalance_shouldReturnNoRank_whenTheCountIsZero() {
            assertThat(ranks.rebalance(0)).isEmpty();
        }
    }
}
