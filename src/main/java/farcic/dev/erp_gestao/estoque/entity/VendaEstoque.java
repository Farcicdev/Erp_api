package farcic.dev.erp_gestao.estoque.entity;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
@Entity
@Table(name = "venda_estoque", uniqueConstraints = @UniqueConstraint(columnNames = {"loja_id", "venda_id"}))
@Getter @Setter @NoArgsConstructor
public class VendaEstoque {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "venda_estoque_seq")
    @SequenceGenerator(name = "venda_estoque_seq", sequenceName = "venda_estoque_seq", allocationSize = 1)
    private Long id;
    @Column(name = "loja_id", nullable = false) private Long lojaId;
    @Column(name = "venda_id", nullable = false) private UUID vendaId;
    @Column(name = "ocorrido_em", nullable = false) private Instant ocorridoEm;
    @Column(name = "recebido_em", nullable = false) private Instant recebidoEm;
    @Column(name = "cancelado_em") private Instant canceladoEm;
    @Column(name = "motivo_cancelamento", length = 500) private String motivoCancelamento;
    @ElementCollection
    @CollectionTable(name = "venda_estoque_item", joinColumns = @JoinColumn(name = "venda_estoque_id"))
    private List<Item> itens = new ArrayList<>();
    @Embeddable @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class Item {
        @Column(name = "produto_id", nullable = false) private Long produtoId;
        @Column(nullable = false, precision = 15, scale = 3) private BigDecimal quantidade;
    }
}
