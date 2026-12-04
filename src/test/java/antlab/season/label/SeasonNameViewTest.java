package antlab.season.label;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import antlab.common.error.DomainException;
import antlab.common.error.ErrorCode;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SeasonNameViewTest {

    private static SeasonNameView blind() {
        SeasonAssetLabel stock = new SeasonAssetLabel(1, 10, 1_234_567, "미국 반도체 공격수 A");
        SeasonAssetLabel etf = new SeasonAssetLabel(1, 11, 2_345_678, null);
        return SeasonNameView.blind(Map.of(10L, stock, 11L, etf), Map.of(1_234_567L, stock, 2_345_678L, etf));
    }

    @Test
    void blindViewShowsLabelsAndKeepsEtfNames() {
        SeasonNameView v = blind();

        assertThat(v.masked(10)).isTrue();
        assertThat(v.displayName(10, "NVIDIA")).isEqualTo("미국 반도체 공격수 A");
        assertThat(v.ticker(10, "NVDA")).isNull();
        assertThat(v.toPublic(10)).isEqualTo(1_234_567L);
        assertThat(v.toInternal(1_234_567L)).isEqualTo(10L);
        assertThat(v.masked(11)).isFalse();
        assertThat(v.displayName(11, "SPY ETF")).isEqualTo("SPY ETF");
        assertThat(v.ticker(11, "SPY")).isEqualTo("SPY");
    }

    @Test
    void aMissingRowFailsClosedInEveryLookup() {
        SeasonNameView v = blind();

        assertThatThrownBy(() -> v.masked(99)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> v.displayName(99, "Real Name")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> v.ticker(99, "REAL")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> v.toPublic(99)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> v.toInternal(99)).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.getCode()).isEqualTo(ErrorCode.ASSET_NOT_IN_POOL));
    }

    @Test
    void realViewIsTheIdentity() {
        SeasonNameView v = SeasonNameView.real();

        assertThat(v.toPublic(5)).isEqualTo(5);
        assertThat(v.toInternal(5)).isEqualTo(5);
        assertThat(v.displayName(5, "Name")).isEqualTo("Name");
        assertThat(v.ticker(5, "T")).isEqualTo("T");
        assertThat(v.masked(5)).isFalse();
    }
}
