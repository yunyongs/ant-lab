package antlab.api.quote;

import antlab.quote.QuoteCatalog;
import antlab.quote.QuoteListDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "quote")
public class QuoteController {

    private final QuoteCatalog quotes;

    public QuoteController(QuoteCatalog quotes) {
        this.quotes = quotes;
    }

    @GetMapping(value = "/api/v1/quotes", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(operationId = "listQuotes", summary = "Quote and anecdote cards / 명언·일화 카드",
            description = "Returns the cards of masters/quotes.csv in file order: sayings with the speaker, one anecdote "
                    + "(not evidence) and one plain calculation. The cards are shown on the season review page only and "
                    + "never enter the turn feed, alerts, rankings or the agent input. A saying is not evidence.\n"
                    + "\n"
                    + "masters/quotes.csv 의 카드를 파일 순서로 준다. 말한 사람이 있는 명언, 증거가 아닌 일화 하나, 단순 산수 하나다. "
                    + "카드는 시즌 복기 화면에만 쓰고 턴 피드·알림·랭킹·에이전트 입력에는 들어가지 않는다. 명언은 증거가 아니다.")
    @ApiResponse(responseCode = "200", description = "Cards in file order / 파일 순서의 카드")
    public QuoteListDto list() {
        return quotes.list();
    }
}
