package forge.ai;

import static org.testng.Assert.*;

import org.testng.annotations.Test;

import forge.game.Game;
import forge.game.ability.AbilityUtils;
import forge.game.ability.ApiType;
import forge.game.card.Card;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;
import forge.game.zone.ZoneType;

/**
 * Flickering a creature combined from a host and an augment returns it combined.
 */
public class AugmentTest extends AITest {

    private Card augment(Game game, Player p, String augmentName, Card host) {
        Card augment = addCardToZone(augmentName, p, ZoneType.Hand);
        SpellAbility sa = augment.getSpellAbilities().stream()
                .filter(s -> s.getApi() == ApiType.Augment && s.getRestrictions().getZone() == ZoneType.Hand)
                .findFirst().orElseThrow();
        game.getAction().checkStateEffects(true);
        sa.setActivatingPlayer(p);
        sa.getTargets().add(host);
        AbilityUtils.resolve(sa);
        game.getAction().checkStateEffects(true);
        return augment;
    }

    /** Puts a spell on the stack with its target and resolves it, then everything it triggers. */
    private void cast(Game game, Player caster, SpellAbility sa, Card target) {
        game.getAction().checkStateEffects(true);
        sa.setActivatingPlayer(caster);
        sa.getTargets().add(target);
        game.getStack().add(sa);
        game.getAction().checkStateEffects(true);
        game.getStack().addAllTriggeredAbilitiesToStack();
        while (!game.getStack().isEmpty()) {
            game.getStack().resolveStack();
            game.getAction().checkStateEffects(true);
            game.getStack().addAllTriggeredAbilitiesToStack();
        }
    }

    @Test
    public void testFlickerReturnsTheCombinedCreature() {
        // Cloudshift returns with "Origin$ All", the hidden-origin path.
        Game game = initAndCreateGame();
        Player p = game.getPlayers().get(1);
        Card kitten = addCard("Adorable Kitten", p);
        Card half = augment(game, p, "Half-Kitten, Half-", kitten);
        cast(game, p, addCardToZone("Cloudshift", p, ZoneType.Hand).getFirstSpellAbility(), kitten);

        assertTrue(p.getCardsIn(ZoneType.Battlefield).anyMatch(c -> c.getName().equals("Half-Kitten, Half-Kitten")),
                "Cloudshift: " + p.getCardsIn(ZoneType.Battlefield));
        assertEquals(half.getZone().getZoneType(), ZoneType.Merged);
    }
}
