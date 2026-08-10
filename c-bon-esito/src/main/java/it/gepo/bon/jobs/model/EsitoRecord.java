package it.gepo.bon.jobs.model;

/**
 * Одна строка из CSV с результатами отработки ("esito") по практике.
 *
 * Типизированная модель вместо Map<String,Object>: компилятор ловит опечатки в
 * названиях полей, а BeanWrapperFieldSetMapper из Spring Batch сам разложит
 * колонки по сеттерам. Названия колонок в CSV (в теге tokenizer/names)
 * задаём как имена этих полей — тогда маппинг идёт автоматом.
 */
public class EsitoRecord {

    private String dataElaborazione;
    private String archivio;
    private String numeroPratica;
    private String nomeDocumentoPdf;
    private String cognomeAderente;
    private String nomeAderente;
    private String codiceFiscale;
    private String tipologiaLavorazione;
    private String numeroMandato;
    private String esito;
    private String dettaglioEsito;

    /** Нормализованный esito: без пробелов и в верхнем регистре (OK / KO / null). */
    public String normalizedEsito() {
        return esito == null ? null : esito.trim().toUpperCase();
    }

    public boolean isOk() { return "OK".equals(normalizedEsito()); }
    public boolean isKo() { return "KO".equals(normalizedEsito()); }

    public String getDataElaborazione() { return dataElaborazione; }
    public void setDataElaborazione(String dataElaborazione) { this.dataElaborazione = dataElaborazione; }

    public String getArchivio() { return archivio; }
    public void setArchivio(String archivio) { this.archivio = archivio; }

    public String getNumeroPratica() { return numeroPratica; }
    public void setNumeroPratica(String numeroPratica) { this.numeroPratica = numeroPratica; }

    public String getNomeDocumentoPdf() { return nomeDocumentoPdf; }
    public void setNomeDocumentoPdf(String nomeDocumentoPdf) { this.nomeDocumentoPdf = nomeDocumentoPdf; }

    public String getCognomeAderente() { return cognomeAderente; }
    public void setCognomeAderente(String cognomeAderente) { this.cognomeAderente = cognomeAderente; }

    public String getNomeAderente() { return nomeAderente; }
    public void setNomeAderente(String nomeAderente) { this.nomeAderente = nomeAderente; }

    public String getCodiceFiscale() { return codiceFiscale; }
    public void setCodiceFiscale(String codiceFiscale) { this.codiceFiscale = codiceFiscale; }

    public String getTipologiaLavorazione() { return tipologiaLavorazione; }
    public void setTipologiaLavorazione(String tipologiaLavorazione) { this.tipologiaLavorazione = tipologiaLavorazione; }

    public String getNumeroMandato() { return numeroMandato; }
    public void setNumeroMandato(String numeroMandato) { this.numeroMandato = numeroMandato; }

    public String getEsito() { return esito; }
    public void setEsito(String esito) { this.esito = esito; }

    public String getDettaglioEsito() { return dettaglioEsito; }
    public void setDettaglioEsito(String dettaglioEsito) { this.dettaglioEsito = dettaglioEsito; }

    @Override
    public String toString() {
        return "EsitoRecord{pratica=" + numeroPratica + ", esito=" + esito + "}";
    }
}
