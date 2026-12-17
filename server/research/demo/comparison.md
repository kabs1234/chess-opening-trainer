# Explaining chess opening moves: three ways to prompt an LLM

The same model explains the same move three times. Only the information in the prompt changes.

- **Mode 1: moves only.** The model sees the moves and relies on its memory.
- **Mode 2: facts.** It also gets engine scores before and after the move, master game statistics, and what the move does on the board. It is told to use nothing else.
- **Mode 3: notes + engine score.** It gets the app's own short notes on the opening and the move, the pieces the moved piece attacks and defends, and the engine score.

Wikibooks is the reference for checking the answers. Its text is not in any prompt. The answers are the model's first replies, unedited.

Model: gemini-3.5-flash-lite.

## 1. Italian Game

**Moves:** 1. e4 e5 2. Nf3 Nc6 **3. Bc4**

**Mode 1: moves only**

You place your bishop on an active diagonal where it immediately attacks the weak f7 square right next to the enemy king. This creates early pressure and prepares a quick castle to keep your king safe. You also help control the center of the board. Next, you should develop your remaining pieces and prepare to castle on your next few moves.

**Mode 2: facts**

You develop your bishop to c4 because it is a very popular choice in master games, picked nearly one fifth of the time. This move keeps the game balanced, with masters winning 29 percent of the time and drawing nearly half. For your next step, you should look to respond to the most common replies by masters, which are Bc5 and Nf6.

**Mode 3: notes + engine score**

You place your bishop on c4 to point it directly at the f7 pawn, which only the black king defends. This move also controls the d5 square and leaves you ready to castle quickly. Your next aim is to castle and play c3 to prepare d4.

**Reference: Wikibooks** ([excerpt](https://en.wikibooks.org/wiki/Chess_Opening_Theory/1._e4/1...e5/2._Nf3/2...Nc6/3._Bc4), CC BY-SA 4.0)

> White develops the bishop to a good square where it controls a valuable diagonal. From c4 the Bishop controls d5 and pressures Black's f7-pawn, the most vulnerable pawn in Blacks position. Having developed both their kingside minor pieces quickly, White is ready to castle. White's plans include a swift attack on f7 and building a big centre with c3 and d4.
>
> There is no immediate threat to Black's position so they have some flexibility in how to respond. It would be good to develop a piece, and there are several options, the top two being 3...Nf6, the Two Knights, or 3...Bc5, the Giuoco Piano, which is a choice of whether to keep or to release control of g5.
>
> 3...Nf6 is the Two Knights defence. This develops a piece and puts pressure on e4.

## 2. Philidor Defence

**Moves:** 1. e4 e5 2. Nf3 d6 **3. d4**

*The app stores this line as a sideline of the Italian Game, so mode 3 received the Italian Game plan.*

**Mode 1: moves only**

You play d4 to seize control of the center of the board with your pawns. By placing two pawns side by side in the middle, you claim more space and restrict where your opponent can move their pieces. This creates a strong foundation from which your army can attack later. Your next goal is to develop your pieces by bringing out your bishops and knights toward the center.

**Mode 2: facts**

You play 3. d4 to make a pawn break. This means your pawn on d4 attacks the enemy pawn on e5. Masters choose this move 89 percent of the time, and White wins 41 percent of those games. Stockfish rates this position slightly in your favor at +0.58. For your next aim, you should prepare to meet Black's most common replies, which are exd4, Nf6, or Nd7.

**Mode 3: notes + engine score**

You strike in the centre at once and challenge e5 while Black pieces are still at home. This fits your opening plan because you develop quickly, castle, and point your c4 bishop at f7, then play c3 to prepare d4. You should aim to develop quickly, castle, and point your c4 bishop at f7.

**Reference: Wikibooks** ([excerpt](https://en.wikibooks.org/wiki/Chess_Opening_Theory/1._e4/1...e5/2._Nf3/2...d6/3._d4), CC BY-SA 4.0)

> White attacks e5 again and threatens to win the pawn. Black must deal with the threat: trade, defend, or counterattack?
>
> If Black allows White to trade into them, dxe5, Black won't even be able to recapture using their d-pawn because it is pinned to their queen, so doing so would allow an unfavourable queen trade.
>
> Most straightforwardly then, Black should trade first. 3...exd4 is the exchange Philidor. This is the main line.

## 3. Queen's Gambit

**Moves:** 1. d4 d5 **2. c4**

**Mode 1: moves only**

You play c4 to challenge your opponent for the center of the board. Right now, Black has a pawn in the very middle that is stopping your d-pawn from moving forward. By pushing your c-pawn, you attack that central black pawn from the side. This creates tension and gives you a chance to control more space. Next, you should aim to develop your knights toward the center to support your pawns.

**Mode 2: facts**

You play 2. c4 to attack the enemy pawn on d5. This move is very popular in master games, chosen 77 percent of the time, and leads to high drawing chances and wins for White. Most masters reply with c6, e6, or dxc4. You should now aim to see how your opponent reacts to this pawn attack.

**Mode 3: notes + engine score**

You play 2. c4 to offer your c-pawn, which attacks the d5 pawn from the side. You do this to draw Black's d5 pawn away from the centre so you can take it over. Because Black declines and stays solid, their c8 bishop becomes shut in. Your next aim is to pin the f6 knight with Bg5, develop calmly, and press on d5.

**Reference: Wikibooks** ([excerpt](https://en.wikibooks.org/wiki/Chess_Opening_Theory/1._d4/1...d5/2._c4), CC BY-SA 4.0)

> The Queen's gambit is one of the oldest openings in chess. White offers a pawn in order to gain control of the centre. This opening is very popular among modern players and is one of the best openings for 1. d4.
>
> 2...dxc4, accepting the gambit, is playable. Black is up a pawn but only temporarily, as it turns out it's impractical for Black to hold onto it. By accepting the gambit Black loses control of e4. White can reclaim the gambitted pawn and take a bigger share of the centre with 3. e4, discovering an attack on c4. The main line however is 3. Nf3, seeking to prevent ...e5 and recovering the pawn later after 3...Nf6 4. e3 e6 5. Bxc4.
>
> Most Black players choose to decline the gambit.

## 4. French Defence, Advance Variation

**Moves:** 1. e4 e6 2. d4 d5 3. e5 **c5**

**Mode 1: moves only**

You play 3...c5 to strike at the base of White's strong center. White has pushed pawns far into your territory, which creates space but also leaves those pawns vulnerable. By attacking the pawn chain from the side, you force White to defend and prevent them from keeping a comfortable grip on the board. You should aim to trade your flank pawn for White's center pawn to open up lines for your pieces.

**Mode 2: facts**

You play 3...c5 to make a pawn break. Your pawn on c5 attacks the enemy pawn on d4. This is a very popular choice because almost all masters play it in this position. You should now expect White to reply most commonly with c3.

**Mode 3: notes + engine score**

You play 3...c5 to attack White's d4 pawn, which is the base of their pawn chain. This attack is your main plan in the whole line. White has taken space with e5, and their d4 pawn holds it up, so you must put pressure on d4. Your next aim is to attack d4 with more pieces, specifically with your knight on c6 and your queen on b6.

**Reference: Wikibooks** ([excerpt](https://en.wikibooks.org/wiki/Chess_Opening_Theory/1._e4/1...e6/2._d4/2...d5/3._e5/3...c5), CC BY-SA 4.0)

> Black's plan is straightforward: they want to eliminate White's pawn chain, and after doing so, will find it easier to develop the pieces of their kingside to good squares. 3...c5 attacks the base of the pawn chain.
>
> Although White's d-pawn is already defended once by the queen, if White allows Black to take on d4 their e-pawn becomes loose and hard to defend. Much better would be for White to retake on d4 with a pawn.
>
> Therefore, 4. c3 is the main line. If 4...cxd4 5. cxd4 and White has replaced their d-pawn and Black's position will be just as cramped as it was before. So, if Black hopes to eliminate the pawn on d4 permanently, they must bring more pressure with ...Nc6 and ...Qb6.

## 5. King's Indian Defence

**Moves:** 1. d4 Nf6 2. c4 g6 3. Nc3 Bg7 4. e4 d6 5. Nf3 **O-O**

**Mode 1: moves only**

You castle to tuck your king safely in the corner away from the center where the fight is happening. This also brings your rook closer to the action, letting it join the game later. Right now, your main goal is to finish developing your remaining pieces and fight for control of the central squares.

**Mode 2: facts**

You play 5...O-O to castle kingside. This move is extremely popular, chosen by 99 percent of masters in this exact position. It keeps your king safe. Master games show this is a solid choice, with 42 percent ending in a draw and Black winning 22 percent of the time. You should now expect White to most commonly reply with Be2.

**Mode 3: notes + engine score**

You play this move to put your king into safety before you open the fight in the centre. The king is safe because the move defends the rook on f8, the pawn on f7, the bishop on g7, and the pawn on h7. 

Next, you should aim to let White build a big centre, then hit it with your move e5. If White closes the centre with d5, the two sides attack on opposite wings: you prepare f5 on the kingside, and White pushes c5 on the queenside.

**Reference: Wikibooks** ([excerpt](https://en.wikibooks.org/wiki/Chess_Opening_Theory/1._d4/1...Nf6/2._c4/2...g6/3._Nc3/3...Bg7/4._e4/4...d6/5._Nf3/5...O-O), CC BY-SA 4.0)

> White has an expansive pawn trio which Black is planning on attacking. White must brace himself because Black's counteroffensive in the centre of the board is about to start with ...e5.
>
> 6\. Be2 is far and away the main move. White prepares to castle, and prevents ...Bg4 from pinning the knight. Black then begins their counter-offensive.
