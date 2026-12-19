package com.learning.mfscreener.repository;

import com.learning.mfscreener.entities.UserCASDetailsEntity;
import com.learning.mfscreener.entities.UserFolioDetailsEntity;
import com.learning.mfscreener.entities.UserSchemeDetailsEntity;
import com.learning.mfscreener.models.projection.PortfolioDetailsProjection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserCASDetailsEntityRepository
        extends JpaRepository<UserCASDetailsEntity, Long>, CustomUserCASDetailsEntityRepository {

    @Query(
            """
            select cas.id from UserCASDetailsEntity cas
            where cas.investorInfoEntity.email = :email and cas.investorInfoEntity.name = :name
            """)
    Optional<Long> findIdByInvestorEmailAndName(@Param("email") String email, @Param("name") String name);

    @Query(
            """
            select cas from UserCASDetailsEntity cas
            left join fetch cas.investorInfoEntity
            left join fetch cas.folioEntities
            where cas.id = :id
            """)
    Optional<UserCASDetailsEntity> findWithFoliosById(@Param("id") Long id);

    @Query(
            """
            select folio from UserFolioDetailsEntity folio
            left join fetch folio.schemeEntities
            where folio.userCasDetailsEntity.id = :id
            """)
    List<UserFolioDetailsEntity> fetchFolioSchemesByCasId(@Param("id") Long id);

    @Query(
            """
            select scheme from UserSchemeDetailsEntity scheme
            left join fetch scheme.transactionEntities
            where scheme.userFolioDetailsEntity.userCasDetailsEntity.id = :id
            """)
    List<UserSchemeDetailsEntity> fetchSchemeTransactionsByCasId(@Param("id") Long id);

    @NativeQuery(
            """
                    WITH tempView
                    AS (
                        SELECT utd.balance,
                            COALESCE(mf.scheme_name, usd.scheme) AS schemeName,
                            usd.amfi AS schemeId,
                            ufd.folio AS folioNumber,
                            utd.user_scheme_detail_id AS schemeDetailId,
                            ROW_NUMBER() OVER (
                                PARTITION BY utd.user_scheme_detail_id ORDER BY utd.transaction_date DESC,
                                    CASE
                                        WHEN utd.type in ('REDEMPTION', 'SWITCH_OUT')
                                            THEN balance
                                        ELSE balance * - 1 -- Negate balance for descending order happens when 2 entries on same date
                                        END ASC -- Ascending order for redemption or switch out, descending otherwise
                                ) AS row_number
                        FROM user_transaction_details utd
                        JOIN user_scheme_details usd ON utd.user_scheme_detail_id = usd.id
                        JOIN user_folio_details ufd ON usd.user_folio_id = ufd.id
                        LEFT JOIN mf_scheme mf ON usd.amfi = mf.scheme_id
                        WHERE utd.type NOT IN (
                                'STAMP_DUTY_TAX',
                                '*** Stamp Duty ***',
                                'STT_TAX'
                                )
                            AND ufd.pan = :pan
                            AND utd.transaction_date <= :asOfDate
                        )
                    SELECT SUM(balance) AS balanceUnits,
                        schemeName,
                        schemeId,
                        folioNumber,
                        schemeDetailId
                    FROM tempView
                    WHERE row_number = 1
                        AND balance <> 0
                    GROUP BY schemeName,
                        schemeId,
                        folioNumber,
                        schemeDetailId
                    """)
    List<PortfolioDetailsProjection> getPortfolioDetails(
            @Param("pan") String panNumber, @Param("asOfDate") LocalDate asOfDate);
}
