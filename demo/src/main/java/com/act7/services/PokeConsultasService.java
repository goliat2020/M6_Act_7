package com.act7.services;

import com.act7.model.Pokemon;
import com.act7.model.pokeEntity;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.SetOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;

@Service
public class PokeConsultasService {

    private static final int VIDA_INICIAL = 100;

    @Autowired
    private FirebaseApp firebaseApp;

    public pokeEntity getVidaPokemons() throws InterruptedException, ExecutionException {
        Firestore db = FirestoreClient.getFirestore(firebaseApp);
        DocumentReference battleRef = db.collection("pokebattles").document("battle1");

        // .get() devuelve un ApiFuture<DocumentSnapshot>
        // Es decir: una promesa de que el documento llegará en el futuro
        DocumentSnapshot docSnapshot = battleRef.get().get(); // get() bloquea hasta obtener el documento

        // Verifica si el documento existe en la base de datos
        if (docSnapshot.exists()) {
            return BattleFirestoreMapper.toBattleEntity(docSnapshot);
        } else {
            pokeEntity estadoInicial = crearBatallaInicial();
            battleRef.set(BattleFirestoreMapper.toFirestoreData(estadoInicial), SetOptions.merge()).get();
            return estadoInicial;
        }
    }

    public pokeEntity recuperarEstadoInicial() throws InterruptedException, ExecutionException {
        return getVidaPokemons();
    }

    public Pokemon savePokemon(Pokemon pokemon) throws InterruptedException, ExecutionException{
        Firestore db = FirestoreClient.getFirestore(firebaseApp);

        DocumentReference docRef = db.collection("pokemones").document();

        String id = docRef.getId();
        pokemon.setId(id);
        docRef.set(pokemon).get();
        return pokemon;

    }

    public pokeEntity aplicarAtaque(String atacante, int puntosAtaque) throws InterruptedException, ExecutionException {
        Firestore db = FirestoreClient.getFirestore(firebaseApp);
        DocumentReference docRef = db.collection("pokebattles").document("battle1");

        DocumentSnapshot docSnapshot = docRef.get().get();
        pokeEntity batallaActual = docSnapshot.exists() ? BattleFirestoreMapper.toBattleEntity(docSnapshot) : crearBatallaInicial();

        if (batallaActual == null) {
            batallaActual = crearBatallaInicial();
        }

        int dano = Math.max(0, puntosAtaque);
        String atacanteNormalizado = atacante == null ? "" : atacante.trim().toLowerCase();

        if ("pokemon1".equals(atacanteNormalizado)) {
            int nuevaVida = Math.max(0, batallaActual.getPokemon2Vida() - dano);
            batallaActual.setPokemon2Vida(nuevaVida);
        } else if ("pokemon2".equals(atacanteNormalizado)) {
            int nuevaVida = Math.max(0, batallaActual.getPokemon1Vida() - dano);
            batallaActual.setPokemon1Vida(nuevaVida);
        } else {
            throw new IllegalArgumentException("El atacante debe ser 'pokemon1' o 'pokemon2'");
        }

        docRef.set(BattleFirestoreMapper.toFirestoreData(batallaActual), SetOptions.merge()).get();
        return batallaActual;
    }

    private pokeEntity crearBatallaInicial() {
        pokeEntity inicial = new pokeEntity();
        inicial.setPokemon1Vida(VIDA_INICIAL);
        inicial.setPokemon2Vida(VIDA_INICIAL);
        return inicial;
    }
}