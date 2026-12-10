package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.model.Pedido;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PedidoRepository extends FirestoreRepository<Pedido> {

    public PedidoRepository(Banco banco) {
        super(banco, "pedidos", Pedido.class, "Pedido");
    }

    /** clienteId nulo traz os pedidos de todos os clientes. */
    public List<Pedido> listarRecentes(String clienteId) {
        Query consulta = clienteId == null ? colecao() : colecao().whereEqualTo("clienteId", clienteId);
        return listar(consulta.orderBy("criadoEm", Query.Direction.DESCENDING).limit(100));
    }
}
