/*
 * Versão de Homologação/Testes
 */
package br.gov.serpro.rtc.domain.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.gov.serpro.rtc.domain.model.entity.NcmAplicavel;

/**
 * Repositório Spring Data JPA que gerencia os vínculos entre códigos NCM e
 * classificações tributárias aplicáveis. É usado para validar se uma mercadoria
 * pode ser enquadrada em determinada classificação, considerando exceções e
 * vigência.
 */
@Repository
public interface NcmAplicavelRepository extends JpaRepository<NcmAplicavel, Long> {

    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM NcmAplicavel n
                WHERE n.ncm = SUBSTRING(:ncm, 1, LENGTH(n.ncm))
                AND n.classificacaoTributaria.id = :idClassificacaoTributaria
                AND :data BETWEEN n.inicioVigencia AND COALESCE(n.fimVigencia, :data)
            )
            """)
    @Cacheable(cacheNames = "NcmAplicavelRepository.temNcmAplicavel")
    boolean temNcmAplicavel(
            @Param("ncm") String ncm,
            @Param("idClassificacaoTributaria") Long idClassificacaoTributaria, 
            @Param("data") LocalDate data);

    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM ExcecaoNcmAplicavel e
                JOIN e.ncmAplicavel n
                WHERE n.ncm = SUBSTRING(:ncm, 1, LENGTH(n.ncm))
                AND e.ncm = SUBSTRING(:ncm, 1, LENGTH(e.ncm))
                AND n.classificacaoTributaria.id = :idClassificacaoTributaria
                AND :data BETWEEN e.inicioVigencia AND COALESCE(e.fimVigencia, :data)
            )
            """)
    @Cacheable(cacheNames = "NcmAplicavelRepository.temExcecaoNcmAplicavel")
    boolean temExcecaoNcmAplicavel(
            @Param("ncm") String ncm,
            @Param("idClassificacaoTributaria") Long idClassificacaoTributaria, 
            @Param("data") LocalDate data);

    /*
     * Indica a existência de vínculo vigente cobrindo o NCM sem NENHUMA
     * exceção vigente associada (o anexo modela um vínculo genérico duplicado
     * por exceção; ver a tabela-verdade em NcmAplicavelService).
     */
    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM NcmAplicavel n
                LEFT JOIN ExcecaoNcmAplicavel e ON e.ncmAplicavel.id = n.id
                WHERE n.ncm = SUBSTRING(:ncm, 1, LENGTH(n.ncm))
                AND n.classificacaoTributaria.id = :idClassificacaoTributaria
                AND :data BETWEEN n.inicioVigencia AND COALESCE(n.fimVigencia, :data)
                AND (e.id IS NULL OR :data NOT BETWEEN e.inicioVigencia AND COALESCE(e.fimVigencia, :data))
            )
            """)
    @Cacheable(cacheNames = "NcmAplicavelRepository.temNcmAplicavelSemExcecao")
    boolean temNcmAplicavelSemExcecao(
            @Param("ncm") String ncm,
            @Param("idClassificacaoTributaria") Long idClassificacaoTributaria, 
            @Param("data") LocalDate data);
    
    /*
     * Entradas recomendadas na cache: 400
     * Memória estimada: ~45 KB
     */
    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM NcmAplicavel n
                WHERE n.classificacaoTributaria.id = :idClassificacaoTributaria
                AND :data BETWEEN n.inicioVigencia AND COALESCE(n.fimVigencia, :data)
            )
            """)
    @Cacheable(cacheNames = "NcmAplicavelRepository.tem")
    boolean tem(
            @Param("idClassificacaoTributaria") Long idClassificacaoTributaria,
            @Param("data") LocalDate data);

    /**
     * Lista classificações tributárias cujo anexo vigente contempla o NCM
     * informado. Respeita códigos-pai e exceções vigentes do anexo.
     */
    @NativeQuery(value = """
        SELECT DISTINCT ct.CLTR_CD
          FROM NCM_APLICAVEL n
          JOIN CLASSIFICACAO_TRIBUTARIA ct ON ct.CLTR_ID = n.NCMA_CLTR_ID
          JOIN SITUACAO_TRIBUTARIA st ON ct.CLTR_SITR_ID = st.SITR_ID
          JOIN TRIBUTO_SITUACAO_TRIBUTARIA tst ON tst.TRST_SITR_ID = st.SITR_ID
          JOIN TRIBUTO tb ON tst.TRST_TBTO_ID = tb.TBTO_ID
          LEFT JOIN EXCECAO_NCM_APLICAVEL e ON e.ENCM_NCMA_ID = n.NCMA_ID
            AND :data BETWEEN e.ENCM_INICIO_VIGENCIA AND COALESCE(e.ENCM_FIM_VIGENCIA, :data)
            AND e.ENCM_NCM_CD = SUBSTRING(:ncm, 1, LENGTH(e.ENCM_NCM_CD))
         WHERE n.NCMA_NCM_CD = SUBSTRING(:ncm, 1, LENGTH(n.NCMA_NCM_CD))
           AND tb.TBTO_ID = 2
           AND :data BETWEEN n.NCMA_INICIO_VIGENCIA AND COALESCE(n.NCMA_FIM_VIGENCIA, :data)
           AND :data BETWEEN ct.CLTR_INICIO_VIGENCIA AND COALESCE(ct.CLTR_FIM_VIGENCIA, :data)
           AND :data BETWEEN st.SITR_INICIO_VIGENCIA AND COALESCE(st.SITR_FIM_VIGENCIA, :data)
           AND :data BETWEEN tst.TRST_INICIO_VIGENCIA AND COALESCE(tst.TRST_FIM_VIGENCIA, :data)
           AND :data BETWEEN tb.TBTO_INICIO_VIGENCIA AND COALESCE(tb.TBTO_FIM_VIGENCIA, :data)
           AND e.ENCM_ID IS NULL
           AND LENGTH(n.NCMA_NCM_CD) <= 8
         ORDER BY ct.CLTR_CD
    """)
    @Cacheable(cacheNames = "NcmAplicavelRepository.listarClassificacoesVinculadasPorNcm")
    List<String> listarClassificacoesVinculadasPorNcm(
            @Param("ncm") String ncm,
            @Param("data") LocalDate data);

    /**
     * Lista classificações tributárias do Imposto Seletivo cujo anexo vigente
     * contempla o NCM informado, respeitando códigos-pai, exceções e vigência.
     */
    @NativeQuery(value = """
        SELECT DISTINCT ct.CLTR_CD
          FROM NCM_APLICAVEL n
          JOIN CLASSIFICACAO_TRIBUTARIA ct ON ct.CLTR_ID = n.NCMA_CLTR_ID
          JOIN SITUACAO_TRIBUTARIA st ON ct.CLTR_SITR_ID = st.SITR_ID
          JOIN TRIBUTO_SITUACAO_TRIBUTARIA tst ON tst.TRST_SITR_ID = st.SITR_ID
          JOIN TRIBUTO tb ON tst.TRST_TBTO_ID = tb.TBTO_ID
          LEFT JOIN EXCECAO_NCM_APLICAVEL e ON e.ENCM_NCMA_ID = n.NCMA_ID
            AND :data BETWEEN e.ENCM_INICIO_VIGENCIA AND COALESCE(e.ENCM_FIM_VIGENCIA, :data)
            AND e.ENCM_NCM_CD = SUBSTRING(:ncm, 1, LENGTH(e.ENCM_NCM_CD))
         WHERE n.NCMA_NCM_CD = SUBSTRING(:ncm, 1, LENGTH(n.NCMA_NCM_CD))
           AND tb.TBTO_ID = 1
           AND :data BETWEEN n.NCMA_INICIO_VIGENCIA AND COALESCE(n.NCMA_FIM_VIGENCIA, :data)
           AND :data BETWEEN ct.CLTR_INICIO_VIGENCIA AND COALESCE(ct.CLTR_FIM_VIGENCIA, :data)
           AND :data BETWEEN st.SITR_INICIO_VIGENCIA AND COALESCE(st.SITR_FIM_VIGENCIA, :data)
           AND :data BETWEEN tst.TRST_INICIO_VIGENCIA AND COALESCE(tst.TRST_FIM_VIGENCIA, :data)
           AND :data BETWEEN tb.TBTO_INICIO_VIGENCIA AND COALESCE(tb.TBTO_FIM_VIGENCIA, :data)
           AND e.ENCM_ID IS NULL
           AND LENGTH(n.NCMA_NCM_CD) <= 8
         ORDER BY ct.CLTR_CD
    """)
    @Cacheable(cacheNames = "NcmAplicavelRepository.listarClassificacoesIsVinculadasPorNcm")
    List<String> listarClassificacoesIsVinculadasPorNcm(
            @Param("ncm") String ncm,
            @Param("data") LocalDate data);

}
