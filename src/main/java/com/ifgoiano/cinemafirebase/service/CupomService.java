package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.CupomAlteracaoRequest;
import com.ifgoiano.cinemafirebase.dto.request.CupomRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Cupom;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.CupomRepository;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CupomService {

    private final Banco banco;
    private final CupomRepository cupons;

    public List<Cupom> listar() {
        return cupons.listar();
    }

    public Cupom buscar(String codigo) {
        return cupons.buscar(codigo.toUpperCase());
    }

    public Cupom criar(CupomRequest novo) {
        Cupom cupom = Cupom.builder()
                .id(novo.codigo().toUpperCase())
                .percentual(novo.percentual())
                .validoAte(novo.validoAte())
                .usosMaximos(novo.usosMaximos())
                .ativo(true)
                .build();
        return banco.transacao(tx -> {
            if (cupons.existe(tx, cupom.id())) {
                throw ApiException.conflito("Ja existe um cupom com este codigo");
            }
            cupons.criar(tx, cupom);
            return cupom;
        });
    }

    public Cupom atualizar(String codigo, CupomAlteracaoRequest a) {
        Cupom atual = buscar(codigo);
        cupons.atualizar(atual.id(), Map.of(
                "percentual", a.percentual(), "validoAte", Mapeador.paraFirestore(a.validoAte()),
                "usosMaximos", a.usosMaximos(), "ativo", a.ativo()));
        return buscar(codigo);
    }

    public void excluir(String codigo) {
        Cupom atual = buscar(codigo);
        if (atual.usos() > 0) {
            throw ApiException.conflito("Cupom ja utilizado nao pode ser excluido; desative-o");
        }
        cupons.excluir(atual.id());
    }
}
