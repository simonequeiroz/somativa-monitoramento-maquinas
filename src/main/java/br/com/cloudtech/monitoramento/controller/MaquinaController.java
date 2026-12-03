package br.com.cloudtech.monitoramento.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cloudtech.monitoramento.models.Maquina;

/**
 * CRUD de máquinas industriais (RF01 e RF03).
 * Os dados ficam em memória enquanto a aplicação está em execução.
 */
@RestController
@RequestMapping("/maquinas")
public class MaquinaController {

    private final Map<Long, Maquina> maquinas = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();

    public MaquinaController() {
        salvar(new Maquina(null, "Máquina CNC 01", "CNC", "Usinagem", "em operação"));
        salvar(new Maquina(null, "Torno Mecânico 02", "Torno", "Usinagem", "parada"));
        salvar(new Maquina(null, "Injetora 03", "Injetora", "Plásticos", "em manutenção"));
    }

    private Maquina salvar(Maquina maquina) {
        maquina.setId(sequencia.incrementAndGet());
        maquinas.put(maquina.getId(), maquina);
        return maquina;
    }

    /** Usado pelo ProducaoController para validar se a máquina existe. */
    public boolean existe(Long id) {
        return id != null && maquinas.containsKey(id);
    }

    /** RF03 - Consultar máquinas cadastradas. */
    @GetMapping
    public List<Maquina> listar() {
        List<Maquina> lista = new ArrayList<>(maquinas.values());
        lista.sort(Comparator.comparing(Maquina::getId));
        return lista;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPorId(@PathVariable Long id) {
        Maquina maquina = maquinas.get(id);
        if (maquina == null) {
            return naoEncontrada(id);
        }
        return ResponseEntity.ok(maquina);
    }

    /** RF01 - Cadastrar máquina. */
    @PostMapping("/cadastro")
    public ResponseEntity<?> cadastrar(@RequestBody Maquina maquina) {
        String erro = validar(maquina);
        if (erro != null) {
            return ResponseEntity.badRequest().body(Map.of("erro", erro));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(salvar(maquina));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(@PathVariable Long id, @RequestBody Maquina dados) {
        Maquina maquina = maquinas.get(id);
        if (maquina == null) {
            return naoEncontrada(id);
        }
        String erro = validar(dados);
        if (erro != null) {
            return ResponseEntity.badRequest().body(Map.of("erro", erro));
        }
        maquina.setNome(dados.getNome());
        maquina.setTipo(dados.getTipo());
        maquina.setSetor(dados.getSetor());
        maquina.setStatus(dados.getStatus());
        return ResponseEntity.ok(maquina);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> excluir(@PathVariable Long id) {
        if (maquinas.remove(id) == null) {
            return naoEncontrada(id);
        }
        return ResponseEntity.noContent().build();
    }

    private String validar(Maquina m) {
        if (m == null || vazio(m.getNome()) || vazio(m.getTipo()) || vazio(m.getSetor()) || vazio(m.getStatus())) {
            return "Os campos nome, tipo, setor e status são obrigatórios";
        }
        return null;
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private ResponseEntity<Map<String, String>> naoEncontrada(Long id) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("erro", "Máquina com id " + id + " não encontrada"));
    }
}
