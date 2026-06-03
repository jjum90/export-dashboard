package com.export.dashboard.batch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * 관세청 APIs.data.go.kr XML 응답 모델
 * XML 구조: <response><header>...</header><body><items><item>...</item></items></body></response>
 */
@JacksonXmlRootElement(localName = "response")
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomsApiResponse {

    @JacksonXmlProperty(localName = "body")
    private Body body;

    public List<TradeData> getTradeDataList() {
        if (body == null || body.items == null || body.items.itemList == null) {
            return Collections.emptyList();
        }
        return body.items.itemList;
    }

    public void setTradeDataList(List<TradeData> list) {
        // backward compat - not used for XML parsing
    }

    public Integer getTotalCount() {
        return body != null ? body.totalCount : null;
    }

    public void setTotalCount(Integer totalCount) {
        if (body != null) body.totalCount = totalCount;
    }

    public Integer getPageNo() {
        return body != null ? body.pageNo : null;
    }

    public void setPageNo(Integer pageNo) {
        if (body != null) body.pageNo = pageNo;
    }

    public Integer getNumOfRows() {
        return body != null ? body.numOfRows : null;
    }

    public void setNumOfRows(Integer numOfRows) {
        if (body != null) body.numOfRows = numOfRows;
    }

    /** apis.data.go.kr는 페이징 없이 전체 데이터를 반환 */
    public boolean hasMorePages() {
        return false;
    }

    public int getNextPageNo() {
        return body != null && body.pageNo != null ? body.pageNo + 1 : 2;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Body {
        @JacksonXmlProperty(localName = "items")
        Items items;

        @JacksonXmlProperty(localName = "numOfRows")
        Integer numOfRows;

        @JacksonXmlProperty(localName = "pageNo")
        Integer pageNo;

        @JacksonXmlProperty(localName = "totalCount")
        Integer totalCount;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Items {
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "item")
        List<TradeData> itemList;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TradeData {

        @JacksonXmlProperty(localName = "year")
        private String year;

        /** 국가별 무역통계 API(getCountryitradeList)에서 반환하는 국가코드 (ISO 3자리) */
        @JacksonXmlProperty(localName = "cntyCd")
        private String cntyCd;

        /** 국가별 무역통계 API(getCountryitradeList)에서 반환하는 국가명(한글) */
        @JacksonXmlProperty(localName = "cntyNm")
        private String cntyNm;

        @JacksonXmlProperty(localName = "hsCode")
        private String hsCode;

        @JacksonXmlProperty(localName = "statKor")
        private String statKor;

        @JacksonXmlProperty(localName = "expDlr")
        private String expDlr;

        @JacksonXmlProperty(localName = "expWgt")
        private String expWgt;

        @JacksonXmlProperty(localName = "impDlr")
        private String impDlr;

        @JacksonXmlProperty(localName = "impWgt")
        private String impWgt;

        @JacksonXmlProperty(localName = "balPayments")
        private String balPayments;

        public String getYear() { return year; }
        public void setYear(String year) { this.year = year; }

        public String getCntyCd() { return cntyCd; }
        public void setCntyCd(String cntyCd) { this.cntyCd = cntyCd; }

        public String getCntyNm() { return cntyNm; }
        public void setCntyNm(String cntyNm) { this.cntyNm = cntyNm; }

        public String getHsCode() { return hsCode; }
        public void setHsCode(String hsCode) { this.hsCode = hsCode; }

        public String getStatKor() { return statKor; }
        public void setStatKor(String statKor) { this.statKor = statKor; }

        public String getExpDlr() { return expDlr; }
        public void setExpDlr(String expDlr) { this.expDlr = expDlr; }

        public String getExpWgt() { return expWgt; }
        public void setExpWgt(String expWgt) { this.expWgt = expWgt; }

        public String getImpDlr() { return impDlr; }
        public void setImpDlr(String impDlr) { this.impDlr = impDlr; }

        public String getImpWgt() { return impWgt; }
        public void setImpWgt(String impWgt) { this.impWgt = impWgt; }

        public String getBalPayments() { return balPayments; }
        public void setBalPayments(String balPayments) { this.balPayments = balPayments; }

        public BigDecimal getExpDlrAsBigDecimal() { return parseBigDecimal(expDlr); }
        public BigDecimal getExpWgtAsBigDecimal() { return parseBigDecimal(expWgt); }
        public BigDecimal getImpDlrAsBigDecimal() { return parseBigDecimal(impDlr); }
        public BigDecimal getImpWgtAsBigDecimal() { return parseBigDecimal(impWgt); }
        public BigDecimal getBalPaymentsAsBigDecimal() { return parseBigDecimal(balPayments); }

        private BigDecimal parseBigDecimal(String value) {
            if (value == null || value.trim().isEmpty()) {
                return BigDecimal.ZERO;
            }
            try {
                return new BigDecimal(value.replaceAll(",", "").trim());
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }

        @Override
        public String toString() {
            return String.format("TradeData[year=%s, cntyCd=%s, hsCode=%s, statKor=%s, expDlr=%s, impDlr=%s]",
                year, cntyCd, hsCode, statKor, expDlr, impDlr);
        }
    }
}
