package com.act7.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.act7.model.Pokemon;
import com.act7.model.AtaqueRequest;
import com.act7.model.pokeEntity;
import com.act7.services.PokeConsultasService;
import com.act7.services.PokeService;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
public class PokeController {

    @Autowired
    private PokeService pokeService;

    @GetMapping("/battle/stream")
    public SseEmitter streamBatalla() {
        return pokeService.agregarCliente();
    }

    @Autowired
    private PokeConsultasService pokeConsultaService;

    @GetMapping("/api/pokemon/vida")
    public pokeEntity getVida() throws Exception {
        return pokeConsultaService.getVidaPokemons();
    }

    @GetMapping("/api/pokemon/estado-inicial")
    public pokeEntity getEstadoInicial() throws Exception {
        return pokeConsultaService.recuperarEstadoInicial();
    }

    @PostMapping("/api/pokemon/ataque")
    public pokeEntity aplicarAtaque(@RequestBody AtaqueRequest request) throws Exception {
        return pokeConsultaService.aplicarAtaque(request.getAtacante(), request.getPuntosAtaque());
    }

    //Save pokemon
    @PostMapping("api/addpokemon")
    public Pokemon postMethodName(@RequestBody Pokemon pokemon) throws Exception{
        return pokeConsultaService.savePokemon(pokemon);
    }
    
}