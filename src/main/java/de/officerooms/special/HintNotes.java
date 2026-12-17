package de.officerooms.special;

/**
 * 0.46.0: survivor notes that tell, in their own words, how the big places work and where their vaults are. They are
 * new books next to {@link Stories} (whose books stay exactly as they are) and lie in the new room types of new worlds:
 * on lecterns in lecture-hall security booths, labs, lobbies and meeting rooms.
 */
public final class HintNotes {

    private HintNotes() {
    }

    public static final Stories.Book[] ALL = {
            new Stories.Book("hint_cards", "Cards", "Night Porter", new String[]{
                    "Three colours of card, three kinds of door. A card opens its own level and every level under it. Nobody tells you that. I am telling you.",
                    "Level 1 is easy. Reception desks, hotel front desks, the security offices behind the walls. Sometimes a house in the dark street has one in a drawer.",
                    "Level 2 lives where people worked with their hands. Labs, the mall offices, the crates in the yard where the lights go out.",
                    "Level 3 is only ever behind another door. Vaults. If you hold a level 3 card, somebody died making sure you would not.",
            }),
            new Stories.Book("hint_tape", "About the Tape", "R. Kowalczyk", new String[]{
                    "You will see yellow and black tape on some walls. Not around a door. Around nothing.",
                    "That is the point. The wall inside the tape is not a wall. Walk into it. It gives like a curtain.",
                    "Behind it: maintenance rooms, closets, a security office nobody used. Most have something. One of them had a card for me.",
                    "Whoever put the tape up wanted people to find these rooms. I do not know if that is kind.",
            }),
            new Stories.Book("hint_hotel", "Front Desk, Night Shift", "Inez", new String[]{
                    "The hotel goes down before it goes up. The vault is in the cellar, under the lobby. Find the way down from the lobby and keep going down.",
                    "The vault door wants a card. The front desk drawers sometimes keep one. The guests' rooms upstairs are a maze; you do not need them for the vault.",
                    "Inside the vault there is a key with three zeros. Room 000. There is no room 000. Take it anyway.",
                    "Hounds sleep in the corridors. Walk, do not run.",
            }),
            new Stories.Book("hint_maze", "The Yellow Rooms", "Okafor (copy)", new String[]{
                    "The maze has three floors and they are joined by long carpet ramps, not stairs. If the carpet starts to rise, follow it.",
                    "The vault is on one of the three floors. Not always the same one. Its door is a security door like the ones up here.",
                    "Tie something to the first ramp you find. Count turns. Only one thing lives there and it is the worst thing. Do not let it see you twice.",
                    "Inside: a spool of thread that does not end. I think it is how the maze was measured.",
            }),
            new Stories.Book("hint_pools", "Chlorine", "Heron (copy)", new String[]{
                    "The tiled halls are calm on top and hollow underneath. Swim down where the water is darkest. There is a maze under the pools.",
                    "At the end of it, a vault. The first chest you open in there holds a pearl that smells of swimming lessons.",
                    "The colony drifts. You hear it before it touches you. Do not stay in the water longer than you need to.",
            }),
            new Stories.Book("hint_industry", "Plant Crew Note", "Plant Crew 3", new String[]{
                    "Eight floors of pipes. Most generator halls are dead. One still hums. Follow the hum, it is louder near the right hall.",
                    "The fuse is in the chest of the first generator hall. It hums in your pocket too.",
                    "The control rooms keep cards. Level 1 and 2. You will want both before you go anywhere else.",
            }),
            new Stories.Book("hint_street", "Mrs. P., Again", "Mrs. P.", new String[]{
                    "Do not knock where the porch light is off and the door is shut. Every third house has someone home and they are not people.",
                    "The houses that are empty have drawers. One of them has a photograph of a family that is not yours.",
                    "It is always the first empty house on the street, counting from the near end. I watched a young man find it. He cried.",
                    "Follow the path. It goes to every door.",
            }),
            new Stories.Book("hint_party", "We Had Fun", "a guest", new String[]{
                    "There are rooms at the party with no balloons and no light. A smile is painted in them. =)",
                    "One of those dark rooms keeps a badge. A smiling badge. The partygoers want it back, so do not stay after you take it.",
                    "Do not accept cake.",
            }),
            new Stories.Book("hint_cinema", "Ticket Stubs", "the projectionist", new String[]{
                    "Every screen has a lost and found. Umbrellas, a shoe, a ticket stub for a film that never played.",
                    "You need the stub. The ones in the first boxes you check are usually there. Something in the dark halls does not like the light from the projector. Neither will you.",
            }),
            new Stories.Book("hint_mall", "Mall Directory, Annotated", "unknown", new String[]{
                    "Three floors. The escalators still go if you walk them. The department stores are the big ones at the ends.",
                    "Top floor, department store. A chest behind the counter. Inside: a pin that says YOU ARE HERE. You are.",
                    "The security office has a level 1 card. The mall offices have level 2.",
            }),
            new Stories.Book("hint_ship", "Boarding Pass", "Lt. P. Danjuma", new String[]{
                    "Some offices end in a departure gate. A real one, with a board that says BOARDING. Walk through the gate and you are on the ship.",
                    "The SS Fun =) has twelve decks. Only one stairwell goes above deck 8. The captain's cabin is up on deck 10, near the bridge.",
                    "The captain's chest has a compass that points somewhere I could not follow. Take it.",
                    "The lifeboats on deck 10 take you back. The mascot waves. Do not wave back.",
            }),
            new Stories.Book("hint_lights", "Loudspeaker Rules", "a yard worker", new String[]{
                    "When the speakers say STOP, the lights go out. Stand still. Put the torch away. Not in your hand, not on the floor next to you.",
                    "If you move, they find you. If you glow, they find you. If you do neither, they walk past you. I have felt one breathe on my neck.",
                    "The wages office is in the shift office in the middle of the yard. Level 2 door. The cards are in the crates by the machines and in the office upstairs.",
                    "Inside the vault: the handle from the main breaker, and a card that opens everything. The handle belongs to the key. Ask Okafor.",
            }),
            new Stories.Book("hint_key", "Ten Things, Shorter", "Abara", new String[]{
                    "Okafor's list, short. Pearl, photograph, thread, room key, fuse: these five melt into a blank.",
                    "The blank, the badge, the ticket, the pin, the compass and the breaker handle make the key.",
                    "Every one of them is in a big place. None of them is in an office. Stop searching desks.",
            }),
            new Stories.Book("hint_skin", "Someone Waved", "June Albright (copy)", new String[]{
                    "I saw a person today. Ordinary clothes. A name over their head like ours. They waved and walked toward me.",
                    "I nearly cried. Then I saw that the name was wrong. Nobody here would call themselves that.",
                    "If someone waves from far away, do not let them get close. Hit them first, or run. A real person will understand. The other kind will not have time to.",
            }),
            new Stories.Book("hint_elevators", "Lift Notes", "Station Operator", new String[]{
                    "The old lifts still work. The panel takes floor numbers. Some floors open into the big places directly.",
                    "If a lift opens onto carpet you have never seen, write down the number. You will want to come back.",
            }),
    };
}
