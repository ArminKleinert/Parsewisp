package de.kleinert.parsewisp.tests.typical;

import de.kleinert.parsewisp.Parsewisp;
import de.kleinert.parsewisp.Sym;
import de.kleinert.parsewisp.parser_options.ParserCreationOptions;
import de.kleinert.parsewisp.parser_options.ParsingOptions;
import de.kleinert.parsewisp.parser_options.UnhideOptions;
import de.kleinert.parsewisp.testutil.PT;
import de.kleinert.parsewisp.result.ParseFailureNode;
import de.kleinert.parsewisp.result.ParseTree;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

class ParsewispCoreTest {
    @Test
    void testAsAndBs() {
        var as_and_bs = Parsewisp.parser(
                """
                        S = AB*
                        AB = A B
                        A = 'a'+
                        B = 'b'+
                        """);
        var text = "aaaaabbbaaaabb";
        var tree = PT.create(
                "S",
                PT.create("AB", PT.create("A", "a", "a", "a", "a", "a"), PT.create("B", "b", "b", "b")),
                PT.create("AB", PT.create("A", "a", "a", "a", "a"), PT.create("B", "b", "b"))
        );

        Assertions.assertEquals(
                tree,
                as_and_bs.parse(text, ParsingOptions.getDefault())
        );

        Assertions.assertEquals(
                tree,
                as_and_bs.parse(text)
        );
    }

    @Test
    void testAsAndBsRegex() {
        var as_and_bs_regex = Parsewisp.parser(
                """
                        S = AB*
                        AB = A B
                        A = #'a'+
                        B = #'b'+
                        """);
        var text = "aaaaabbbaaaabb";
        var tree = PT.create(
                "S",
                PT.create("AB", PT.create("A", "a", "a", "a", "a", "a"), PT.create("B", "b", "b", "b")),
                PT.create("AB", PT.create("A", "a", "a", "a", "a"), PT.create("B", "b", "b"))
        );

        Assertions.assertEquals(
                tree,
                as_and_bs_regex.parse(text, ParsingOptions.getDefault())
        );

        Assertions.assertEquals(
                tree,
                as_and_bs_regex.parse(text)
        );
    }

    @Test
    void testAsAndBsHiccup() {
        final var as_and_bs = Parsewisp.parser(
                """
                        S = AB*
                        AB = A B
                        A = 'a'+
                        B = 'b'+
                        """);
        var text = "aaaaabbbaaaabb";
        var tree = PT.create(
                "S",
                PT.create("AB", PT.create("A", "a", "a", "a", "a", "a"), PT.create("B", "b", "b", "b")),
                PT.create("AB", PT.create("A", "a", "a", "a", "a"), PT.create("B", "b", "b"))
        );
        var abTag = Sym.sym("AB");
        var aTag = Sym.sym("A");
        var bTag = Sym.sym("B");
        var treeHiccup = List.of(
                Sym.sym("S"),
                List.of(abTag, List.of(aTag, "a", "a", "a", "a", "a"), List.of(bTag, "b", "b", "b")),
                List.of(abTag, List.of(aTag, "a", "a", "a", "a"), List.of(bTag, "b", "b"))
        );

        Assertions.assertEquals(
                treeHiccup,
                tree.toRawList()
        );

        Assertions.assertEquals(
                treeHiccup,
                as_and_bs.parse(text, ParsingOptions.getDefault()).castToParseSuccess().toRawList()
        );
    }

    @Test
    void testAsAndBsVariation1() {
        var as_and_bs_variation1 = Parsewisp.parser(
                """
                        S = AB*
                        AB = 'a'+ 'b'+
                        """);
        var text = "aaaaabbbaaaabb";

        var res = PT.create("S",
                PT.create("AB", "a", "a", "a", "a", "a", "b", "b", "b"),
                PT.create("AB", "a", "a", "a", "a", "b", "b"));

        Assertions.assertEquals(
                res,
                as_and_bs_variation1.parse(text));
    }

    @Test
    void testAsAndBsVariation2() {
        var as_and_bs_variation2 = Parsewisp.parser(
                """
                        S = ('a'+ 'b'+)*
                        """);
        var text = "aaaaabbbaaaabb";

        var res = PT.create(
                "S",
                "a", "a", "a", "a", "a", "b", "b", "b", "a", "a", "a", "a", "b", "b");
        var resList = List.of(
                Sym.sym("S"),
                "a", "a", "a", "a", "a", "b", "b", "b", "a", "a", "a", "a", "b", "b");

        Assertions.assertEquals(
                res,
                as_and_bs_variation2.parse(text));
        Assertions.assertEquals(
                resList,
                as_and_bs_variation2.parse(text).castToParseSuccess().toRawList());
    }

    @Test
    void testParenAb() {
        var paren_ab = Parsewisp.parser(
                """
                        paren-wrapped = '(' seq-of-A-or-B ')'
                        seq-of-A-or-B = ('a' | 'b')*
                        """);
        var text = "(aba)";
        var tree = PT.create("paren-wrapped",
                "(",
                PT.create("seq-of-A-or-B", "a", "b", "a"),
                ")");

        Assertions.assertEquals(tree, paren_ab.parse(text, ParsingOptions.getDefault()));

        Assertions.assertEquals(paren_ab.parse(text, ParsingOptions.getDefault()), paren_ab.parse(text));
    }

    @Test
    void testParenAbHideParens() {
        var paren_ab_hide_parens = Parsewisp.parser(
                """
                        paren-wrapped = <'('> seq-of-A-or-B <')'>
                        seq-of-A-or-B = ('a' | 'b')*
                        """);
        var text = "(aba)";
        var tree = PT.create("paren-wrapped",
                PT.create("seq-of-A-or-B", "a", "b", "a"));

        Assertions.assertEquals(tree, paren_ab_hide_parens.parse(text, ParsingOptions.getDefault()));
        Assertions.assertEquals(paren_ab_hide_parens.parse(text, ParsingOptions.getDefault()), paren_ab_hide_parens.parse(text));
    }

    @Test
    void testParenAbManuallyFlattened() {
        var paren_ab_manually_flattened = Parsewisp.parser(
                """
                        paren-wrapped = <'('> ('a' | 'b')* <')'>
                        """);
        var text = "(aba)";
        var tree = PT.create("paren-wrapped", "a", "b", "a");

        Assertions.assertEquals(tree, paren_ab_manually_flattened.parse(text, ParsingOptions.getDefault()));
        Assertions.assertEquals(paren_ab_manually_flattened.parse(text, ParsingOptions.getDefault()), paren_ab_manually_flattened.parse(text));
    }

    @Test
    void testParenAbHideTag() {
        var paren_ab_hide_tag = Parsewisp.parser(
                """
                        paren-wrapped = <'('> seq-of-A-or-B <')'>
                        <seq-of-A-or-B> = ('a' | 'b')*
                        """);
        var text = "(aba)";
        var tree = PT.create("paren-wrapped", "a", "b", "a");

        Assertions.assertEquals(tree, paren_ab_hide_tag.parse(text, ParsingOptions.getDefault()));
        Assertions.assertEquals(paren_ab_hide_tag.parse(text, ParsingOptions.getDefault()), paren_ab_hide_tag.parse(text));
    }

    @Test
    void testParenAbHideBothTags() {
        var paren_ab_hide_both_tags = Parsewisp.parser(
                """
                        <paren-wrapped> = <'('> seq-of-A-or-B <')'>
                        <seq-of-A-or-B> = ('a' | 'b')*
                        """);
        var text = "(aba)";

        // Sadly, Parsewisp can not output untagged trees.
        // The expected result for Instaparse is as follows:
        //    (paren-ab-hide-both-tags "(aba)") ;=> ("a" "b" "a")
        var tree = PT.create(ParseTree.NULL_TAG.content().name(), "a", "b", "a");

        // That raw output can be achieved by manual conversion:
        Assertions.assertEquals(List.of("a", "b", "a"), tree.toRawList());

        Assertions.assertEquals(tree, paren_ab_hide_both_tags.parse(text, ParsingOptions.getDefault()));
        Assertions.assertEquals(paren_ab_hide_both_tags.parse(text, ParsingOptions.getDefault()), paren_ab_hide_both_tags.parse(text));
    }

    @Test
    void testParserAsFunction() {
        var text = "aaaa";
        var grammar = "S = 'a' S / 'a' ";
        var tree =
                PT.create("S", "a", PT.create("S", "a", PT.create("S", "a", PT.create("S", "a"))));

        Assertions.assertEquals(tree, Parsewisp.parser(grammar).parse(text));
    }

    @Test
    void testParserAsFunction2() {
        var text = "aaaa";
        var grammar = "S = S 'a' / ε";
        var tree =
                PT.create("S",
                        PT.create("S",
                                PT.create("S",
                                        PT.create("S",
                                                PT.create("S"), "a"), "a"), "a"), "a");

        Assertions.assertEquals(tree, Parsewisp.parser(grammar).parse(text));
    }

    @Test
    void testAmbiguousParses() {
        var ambiguous = Parsewisp.parser(
                """
                        S = A A
                        A = 'a'*
                        """);
        var text = "aaaaaa";

        var treesAmbiguous = List.of(
                PT.create("S", PT.create("A", "a"), PT.create("A", "a", "a", "a", "a", "a")),
                PT.create("S", PT.create("A", "a", "a", "a", "a", "a", "a"), PT.create("A")),
                PT.create("S", PT.create("A", "a", "a"), PT.create("A", "a", "a", "a", "a")),
                PT.create("S", PT.create("A", "a", "a", "a"), PT.create("A", "a", "a", "a")),
                PT.create("S", PT.create("A", "a", "a", "a", "a"), PT.create("A", "a", "a")),
                PT.create("S", PT.create("A", "a", "a", "a", "a", "a"), PT.create("A", "a")),
                PT.create("S", PT.create("A"), PT.create("A", "a", "a", "a", "a", "a", "a"))
        );

        Assertions.assertEquals(treesAmbiguous, ambiguous.parses(text));
        Assertions.assertEquals(treesAmbiguous, ambiguous.parses(text, ParsingOptions.getDefault()));
    }

    @Test
    void testUnambiguousParses() {
        var not_ambiguous = Parsewisp.parser(
                """
                        S = A A
                        A = #'a*'
                        """);
        var text = "aaaaaa";

        var treesUnambiguous = List.of(
                PT.create("S", PT.create("A", text), PT.create("A", ""))
        );

        Assertions.assertEquals(treesUnambiguous, not_ambiguous.parses(text));
        Assertions.assertEquals(treesUnambiguous, not_ambiguous.parses(text, ParsingOptions.getDefault()));
    }

    @Test
    void testLookaheadExample() {
        var lookahead_example = Parsewisp.parser(
                """
                        S = &'ab' ('a' | 'b')+
                        """);
        var text = "abaaaab";
        var tree = PT.create("S", "a", "b", "a", "a", "a", "a", "b");
        Assertions.assertEquals(tree, lookahead_example.parse(text));
        Assertions.assertEquals(tree, lookahead_example.parse(text, ParsingOptions.getDefault()));
    }

    @Test
    void testLookaheadExampleFailure() {
        var lookahead_example = Parsewisp.parser(
                """
                        S = &'ab' ('a' | 'b')+
                        """);
        var text = "bbaaaab";

        Assertions.assertFalse(lookahead_example.parse(text).isSuccess());
        Assertions.assertTrue(lookahead_example.parse(text).isFailure());
    }

    @Test
    void testNegativeLookaheadExample() {
        var negative_lookahead_example = Parsewisp.parser(
                """
                        S = !'ab' ('a' | 'b')+
                        """);
        var text = "bbaaaab";
        var tree = PT.create("S", "b", "b", "a", "a", "a", "a", "b");

        Assertions.assertEquals(tree, negative_lookahead_example.parse(text));
    }

    @Test
    void testNegativeLookaheadExampleFailure() {
        var negative_lookahead_example = Parsewisp.parser(
                """
                        S = !'ab' ('a' | 'b')+
                        """);
        var text = "abaaaab";

        Assertions.assertFalse(negative_lookahead_example.parse(text).isSuccess());
        Assertions.assertTrue(negative_lookahead_example.parse(text).isFailure());
    }

    @Test
    void testCharRangeExampleFailure() {
        var p = Parsewisp.parser("""
                Regex = (CharNonRange | Range) +
                Range = Char <'-'> Char
                CharNonRange = Char ! ('-' Char)
                Char = #'[-x]' | 'c' (! 'd') 'x'
                """);

        var tree = PT.create("Regex",
                PT.create("Range",
                        PT.create("Char", "x"),
                        PT.create("Char", "c", "x")));

        Assertions.assertEquals(
                tree,
                p.parse("x-cx")
        );
        Assertions.assertEquals(
                List.of(tree),
                p.parses("x-cx")
        );
    }

    @Test
    void testAmbiguousTokenizer() {
        var ambiguous_tokenizer = Parsewisp.parser(
                """
                        sentence = token (<whitespace> token)*
                        <token> = keyword | identifier
                        whitespace = #'\\s+'
                        identifier = #'[a-zA-Z]+'
                        keyword = 'cond' | 'defn'
                        """);
        var text = "defn my cond";
        var trees = Set.of(
                PT.create("sentence", PT.create("identifier", "defn"), PT.create("identifier", "my"), PT.create("identifier", "cond")),
                PT.create("sentence", PT.create("keyword", "defn"), PT.create("identifier", "my"), PT.create("identifier", "cond")),
                PT.create("sentence", PT.create("identifier", "defn"), PT.create("identifier", "my"), PT.create("keyword", "cond")),
                PT.create("sentence", PT.create("keyword", "defn"), PT.create("identifier", "my"), PT.create("keyword", "cond"))
        );
        var parses = Set.of(ambiguous_tokenizer.parses(text, ParsingOptions.getDefault()).toArray());
        Assertions.assertEquals(trees, parses);
    }

    @Test
    void testUnambiguousTokenizer() {
        var unambiguous_tokenizer = Parsewisp.parser(
                """
                        sentence = token (<whitespace> token)*
                        <token> = keyword | !keyword identifier
                        whitespace = #'\\s+'
                        identifier = #'[a-zA-Z]+'
                        keyword = 'cond' | 'defn'
                        """);
        var text = "defn my cond";
        var trees = List.of(
                PT.create("sentence", PT.create("keyword", "defn"), PT.create("identifier", "my"), PT.create("keyword", "cond"))
        );

        Assertions.assertEquals(trees, unambiguous_tokenizer.parses(text, ParsingOptions.getDefault()));
    }

    @Test
    void testPreferentialTokenizer() {
        var preferential_tokenizer = Parsewisp.parser(
                """
                        sentence = token (<whitespace> token)*
                        <token> = keyword / identifier
                        whitespace = #'\\s+'
                        identifier = #'[a-zA-Z]+'
                        keyword = 'cond' | 'defn'
                        """);
        var text = "defn my cond";
        var trees = Set.of(
                PT.create("sentence", PT.create("keyword", "defn"), PT.create("identifier", "my"), PT.create("keyword", "cond")),

                PT.create("sentence", PT.create("identifier", "defn"), PT.create("identifier", "my"), PT.create("keyword", "cond")),

                PT.create("sentence", PT.create("keyword", "defn"), PT.create("identifier", "my"), PT.create("identifier", "cond")),

                PT.create("sentence", PT.create("identifier", "defn"), PT.create("identifier", "my"), PT.create("identifier", "cond"))
        );
        var parses = Set.of(preferential_tokenizer.parses(text, ParsingOptions.getDefault()).toArray());
        Assertions.assertEquals(trees, parses);
    }

    @Test
    void testRepeatedA() {
        var repeated_a = Parsewisp.parser("""
                S = 'a'+
                """);

        var text = "aaaaaa";
        var trees = List.of(
                PT.create("S", "a", "a", "a", "a", "a", "a")
        );

        Assertions.assertEquals(trees, repeated_a.parses(text, ParsingOptions.getDefault()));

        var partialOpts = ParsingOptions.getDefault().withPartial(true);
        var treesPartial = List.of(
                PT.create("S", "a"),
                PT.create("S", "a", "a"),
                PT.create("S", "a", "a", "a"),
                PT.create("S", "a", "a", "a", "a"),
                PT.create("S", "a", "a", "a", "a", "a"),
                PT.create("S", "a", "a", "a", "a", "a", "a")
        );

        Assertions.assertEquals(treesPartial, repeated_a.parses(text, partialOpts));
    }

    @Test
    void testWordsAndNumbersOneCharacterAtATime() {
        var words_and_numbers_one_character_at_a_time = Parsewisp.parser(
                """
                        sentence = token (<whitespace> token)*
                        <token> = word | number
                        whitespace = #'\\s+'
                        word = letter+
                        number = digit+
                        <letter> = #'[a-zA-Z]'
                        <digit> = #'[0-9]'
                        """);
        var text = "abc 123 def";
        var tree = PT.create("sentence",
                PT.create("word", "a", "b", "c"),
                PT.create("number", "1", "2", "3"),
                PT.create("word", "d", "e", "f"));

        Assertions.assertEquals(tree, words_and_numbers_one_character_at_a_time.parse(text, ParsingOptions.getDefault()));
    }

    @Test
    void testArithmeticGrammar() {
        var arithmetic = Parsewisp.parser(
                """
                        expr = add-sub
                        <add-sub> = mul-div | add | sub
                        add = add-sub <'+'> mul-div
                        sub = add-sub <'-'> mul-div
                        <mul-div> = term | mul | div
                        mul = mul-div <'*'> term
                        div = mul-div <'/'> term
                        <term> = number | <'('> add-sub <')'>
                        number = #'[0-9]+'
                        """);
        var text = "1-2/(3-4)+5*6";
        var tree = PT.create("expr",
                PT.create("add",
                        PT.create("sub",
                                PT.create("number", "1"),
                                PT.create("div",
                                        PT.create("number", "2"),
                                        PT.create("sub",
                                                PT.create("number", "3"),
                                                PT.create("number", "4")))),
                        PT.create("mul",
                                PT.create("number", "5"),
                                PT.create("number", "6")))
        );

        Assertions.assertEquals(tree, arithmetic.parse(text, ParsingOptions.getDefault()));
    }

    @Test
    void testTrickyEbnfBuild() {
        var tricky_ebnf_build = Parsewisp.parser("""
                        S = A | B
                        <A> = '='*
                        B = 'b' '='
                        """,
                ParserCreationOptions.getDefault().withStartProduction(Sym.sym("S")));
        var text1 = "===";
        var text2 = "b=";
        var tree1 = PT.create("S", "=", "=", "=");
        var tree2 = PT.create("S", PT.create("B", "b", "="));

        Assertions.assertEquals(tree1, tricky_ebnf_build.parse(text1, ParsingOptions.getDefault()));
        Assertions.assertEquals(tree2, tricky_ebnf_build.parse(text2, ParsingOptions.getDefault()));
    }

    @Test
    void testFail() {
        Assertions.assertEquals(
                PT.create("S", "a"),
                Parsewisp.parser("S = A\n<A> = 'a'").parse("a"));
        Assertions.assertEquals(
                PT.create("S", PT.create("A")),
                Parsewisp.parser("S = A\nA = <'a'>").parse("a"));
    }

    @Test
    void testOptionalRepeat() {
        var parser = Parsewisp.parser("S = ('a'?)+");
        var tree = PT.create("S");

        Assertions.assertEquals(tree, parser.parse(""));
    }

    @Test
    void testDot() {
        var parser = Parsewisp.parser("""
                a = b c .
                b = 'b' .
                c = 'c' .
                """);
        var tree = PT.create("a",
                PT.create("b", "b"),
                PT.create("c", "c"));

        Assertions.assertEquals(tree, parser.parse("bc"));
    }

    @Test
    void testUnhide1() {
        var text = "(ababa)";
        var treeNormal = PT.create("paren-wrapped",
                PT.create("seq-of-A-or-B",
                        "a", "b", "a", "b", "a"));
        var treeWParen = PT.create("paren-wrapped",
                "(",
                PT.create("seq-of-A-or-B",
                        "a", "b", "a", "b", "a"),
                ")");
        var p = Parsewisp.parser(
                """
                        paren-wrapped = <'('> seq-of-A-or-B <')'>
                        seq-of-A-or-B = ('a' | 'b')*
                        """);

        Assertions.assertEquals(treeNormal, p.parse(text));
        Assertions.assertEquals(treeWParen,
                p.parse(text, ParsingOptions.getDefault().withUnhide(UnhideOptions.CONTENT)));
        Assertions.assertEquals(treeWParen,
                p.parse(text, ParsingOptions.getDefault().withUnhide(UnhideOptions.ALL)));
        Assertions.assertEquals(treeNormal,
                p.parse(text, ParsingOptions.getDefault().withUnhide(UnhideOptions.TAGS)));
    }

    @Test
    void testUnhide2() {
        var p = Parsewisp.parser(
                """
                        paren-wrapped = <'('> seq-of-A-or-B <')'>
                        <seq-of-A-or-B> = ('a' | 'b')*
                        """);
        var text = "(ababa)";
        var treeWTag = PT.create("paren-wrapped",
                PT.create("seq-of-A-or-B",
                        "a", "b", "a", "b", "a"));
        var treeWAll = PT.create("paren-wrapped",
                "(",
                PT.create("seq-of-A-or-B",
                        "a", "b", "a", "b", "a"),
                ")");

        Assertions.assertEquals(treeWTag,
                p.parse(text, ParsingOptions.getDefault().withUnhide(UnhideOptions.TAGS)));

        Assertions.assertEquals(treeWAll,
                p.parse(text, ParsingOptions.getDefault().withUnhide(UnhideOptions.ALL)));
    }

    @Test
    void testEpsEquivalence() {
        var opts = ParserCreationOptions.getDefault();
        Assertions.assertEquals(
                PT.create("S"),
                Parsewisp.parser("S = eps", opts).parse(""));
        Assertions.assertEquals(
                PT.create("S"),
                Parsewisp.parser("S = epsilon", opts).parse(""));
        Assertions.assertEquals(
                PT.create("S"),
                Parsewisp.parser("S = Epsilon", opts).parse(""));
        Assertions.assertEquals(
                PT.create("S"),
                Parsewisp.parser("S = EPSILON", opts).parse(""));
        Assertions.assertEquals(
                PT.create("S"),
                Parsewisp.parser("S = ε", opts).parse(""));
    }

    @Test
    void testEpsFail() {
        var opts = ParserCreationOptions.getDefault();
        Assertions.assertTrue(
                Parsewisp.parser("S = eps", opts)
                        .parse("a")
                        .isFailure());
        Assertions.assertTrue(
                Parsewisp.parser("S = epsilon", opts)
                        .parse("a")
                        .isFailure());
        Assertions.assertTrue(
                Parsewisp.parser("S = Epsilon", opts)
                        .parse("a")
                        .isFailure());
        Assertions.assertTrue(
                Parsewisp.parser("S = EPSILON", opts)
                        .parse("a")
                        .isFailure());
        Assertions.assertTrue(
                Parsewisp.parser("S = ε", opts)
                        .parse("a")
                        .isFailure());
    }

    @Test
    void testWordsAndNumbers() {
        var words_and_numbers = Parsewisp.parser(
                """
                        sentence = token (<whitespace> token)*
                        <token> = word | number
                        whitespace = #'\\s+'
                        word = #'[a-zA-Z]+'
                        number = #'[0-9]+'
                        """);
        var text = "ab 123 cd";
        var treeWithoutTokenTag = PT.create(
                "sentence",
                PT.create("word", "ab"),
                PT.create("number", "123"),
                PT.create("word", "cd")
        );
        var treeFull = PT.create(
                "sentence",
                PT.create("token", PT.create("word", "ab")),
                PT.create("whitespace", " "),
                PT.create("token", PT.create("number", "123")),
                PT.create("whitespace", " "),
                PT.create("token", PT.create("word", "cd"))
        );
        Assertions.assertEquals(treeWithoutTokenTag, words_and_numbers.parse(text));

        Assertions.assertEquals(treeFull, words_and_numbers.parse(text, ParsingOptions.getDefault().withUnhide(UnhideOptions.ALL)));
    }

    @Test
    void testWordsAndNumbersAutoWhitespace() {
        var p = Parsewisp.parser(
                """
                        sentence = token+
                        <token> = word | number
                        word = #'[a-zA-Z]+'
                        number = #'[0-9]+'
                        """,
                ParserCreationOptions.getDefault().withWhitespaceParser(Parsewisp.parser("whitespace = #'\\s+'")));
        var p2 = Parsewisp.parser(
                """
                        sentence = token+
                        <token> = word | number
                        word = #'[a-zA-Z]+'
                        number = #'[0-9]+'
                        """,
                ParserCreationOptions.getDefault().withWhitespaceParser(
                        Parsewisp.parser("whitespace = #'\\s+'", ParserCreationOptions.getDefault())));
        var tree = PT.create(
                "sentence",
                PT.create("word", "ab"),
                PT.create("number", "123"),
                PT.create("word", "cd")
        );

        Assertions.assertEquals(tree, p.parse("ab 123 cd"));
        Assertions.assertEquals(tree, p.parse(" ab 123 cd "));

        Assertions.assertEquals(tree, p2.parse("ab 123 cd"));
        Assertions.assertEquals(tree, p2.parse(" ab 123 cd "));
    }

    @Test
    void testWordsAndNumbersAutoWhitespaceAndComments() {
        var ws = Parsewisp.parser(
                """
                        ws-or-comments = #'\\s+' | comments
                        comments = comment+
                        comment = '(*' inside-comment* '*)'
                        inside-comment =  !'*)' !'(*' #'.' | comment
                        """,
                ParserCreationOptions.getDefault().withWhitespaceParser(Parsewisp.parser("whitespace = #'\\s+'")));
        var words_and_numbers_auto_whitespace_and_comments = Parsewisp.parser(
                """
                        sentence = token+
                        <token> = word | number
                        word = #'[a-zA-Z]+'
                        number = #'[0-9]+'
                        """,
                ParserCreationOptions.getDefault().withWhitespaceParser(ws));
        var tree = PT.create(
                "sentence",
                PT.create("word", "abc"),
                PT.create("number", "123"),
                PT.create("word", "def")
        );

        Assertions.assertEquals(
                tree,
                words_and_numbers_auto_whitespace_and_comments
                        .parse(" abc 123  def "));
        Assertions.assertEquals(
                tree,
                words_and_numbers_auto_whitespace_and_comments
                        .parse(" abc 123 (* (*de*)f *) def"));
    }

    @Test
    void testEatA() {
        var p = Parsewisp.parser("Aeater = #'[a]'+",
                ParserCreationOptions.getDefault());
        var tree = PT.create(
                "Aeater",
                "a", "a", "a", "a", "a", "a", "a", "a",
                new ParseFailureNode("bbbbbb", Sym.sym("failure"), 8, 14)
        );

        var text = "aaaaaaaabbbbbb";

        Assertions.assertEquals(tree, p.parse(text, ParsingOptions.getDefault().withEmbedFailureInParseTree(true)));
    }

    @Test
    void testIntOrDouble() {
        var int_or_double = Parsewisp.parser(
                """
                        ws = #'\\s+';
                        Int = #'[0-9]+';
                        Double = #'[0-9]+\\.[0-9]*|\\.[0-9]+';
                        <ConstExpr> = Int | Double;
                        Input = ConstExpr <ws> ConstExpr;
                        """,
                ParserCreationOptions.getDefault().withStartProduction(Sym.sym("Input")));
        var tree = PT.create(
                "Input",
                PT.create("Int", "31"),
                PT.create("Double", "0.2")
        );

        var text = "31 0.2";

        Assertions.assertEquals(tree, int_or_double.parse(text));
    }

    @Test
    void testGreedyRegex() {
        {
            var p = Parsewisp.parser("S = #'\\s*'");
            var text = "     ";
            var tree = PT.create("S", text);

            Assertions.assertEquals(tree, p.parse(text));
        }
        {
            var p = Parsewisp.parser("S = #'a+'");
            var text = "aaaaaa";
            var tree = PT.create("S", text);

            Assertions.assertEquals(tree, p.parse(text));
        }
    }

    @Test
    void testSimpleOrderedChoice() {
        var p = Parsewisp.parser("S = 'a' / ε");

        Assertions.assertEquals(PT.create("S"), p.parse(""));
        Assertions.assertEquals(PT.create("S", "a"), p.parse("a"));
    }

    @Test
    void testStarRepetitionFailures() {
        var p = Parsewisp.parser("S = 'a'*");

        Assertions.assertTrue(p.parse("AaaAaa").isFailure());
        Assertions.assertTrue(p.parse("").isSuccess());
    }

    @Test
    void testStarRepetitionFailuresTotal() {
        var p = Parsewisp.parser("S = 'a'*");
        var opts = ParsingOptions.getDefault().withEmbedFailureInParseTree(true);

        Assertions.assertEquals(
                PT.create("S",
                        new ParseFailureNode(
                                "AaaAaa",
                                Sym.sym("failure"),
                                0, 6)),
                p.parse("AaaAaa", opts)
        );

        Assertions.assertTrue(p.parse("", opts).isSuccess());
    }

    @Test
    void testPlusRepetitionFailures() {
        var p = Parsewisp.parser("S = 'a'+");

        Assertions.assertTrue(p.parse("AaaAaa").isFailure());
        Assertions.assertTrue(p.parse("").isFailure());
    }

    @Test
    void testPlusRepetitionFailuresTotal() {
        var p = Parsewisp.parser("S = 'a'+");
        var opts = ParsingOptions.getDefault().withEmbedFailureInParseTree(true);

        Assertions.assertEquals(
                PT.create("S",
                        new ParseFailureNode(
                                "AaaAaa",
                                Sym.sym("failure"),
                                0, 6)),
                p.parse("AaaAaa", opts)
        );

        Assertions.assertEquals(
                PT.create("S",
                        new ParseFailureNode(
                                "",
                                Sym.sym("failure"),
                                0, 0)),
                p.parse("", opts));
    }

    @Test
    void testStringVsStringCi() {
        var text = "AaaAaa";

        var pStandard0 = Parsewisp.parser("S = 'a'+");
        Assertions.assertTrue(pStandard0.parse(text).isFailure());

        var pStandard1 = Parsewisp.parser("S = %s'a'+");
        Assertions.assertTrue(pStandard1.parse(text).isFailure());

        var tree = PT.create("S", "a", "a", "a", "a", "a", "a");
        var pCaseInsensitive = Parsewisp.parser("S = %i'a'+");
        Assertions.assertEquals(tree, pCaseInsensitive.parse(text));

        var pCaseInsensitiveOption = Parsewisp.parser("S = 'a'+",
                ParserCreationOptions.create(
                        null, null, null, true, null, true
                ));
        Assertions.assertEquals(tree, pCaseInsensitiveOption.parse(text));
    }

    @Test
    void testAutoWhitespaceExamples() {
        var auto_whitespace_example = Parsewisp.parser(
                """
                        S = A B
                        <A> = 'foo'
                        <B> = #'\\d+'
                        """,
                ParserCreationOptions.getDefault().withWhitespaceParser(Parsewisp.parser("whitespace = #'\\s+'")));
        var tree = PT.create("S", "foo", "123");
        var text = "foo 123";

        Assertions.assertEquals(tree, auto_whitespace_example.parse(text));
    }

    @Test
    void testAutoWhitespaceExample2() {
        var auto_whitespace_example2 = Parsewisp.parser(
                """
                        S = A B
                        <A> = 'foo'
                        <B> = #'\\d+'
                        """,
                ParserCreationOptions.getDefault().withWhitespaceParser(
                        Parsewisp.parser("whitespace = #'\\s+'", ParserCreationOptions.getDefault())));
        var tree = PT.create("S", "foo", "123");
        var text = "foo 123";

        Assertions.assertEquals(tree, auto_whitespace_example2.parse(text));
    }

    @Test
    void testRegexFail() {
        Assertions.assertTrue(
                Parsewisp.parser("f = #'asdf'").parse("asdf").isSuccess());
        Assertions.assertTrue(
                Parsewisp.parser("f = #'asdf'").parse("").isFailure());
        Assertions.assertFalse(
                Parsewisp.parser("f = #'asdf'").parse("").isSuccess());
    }

    @Test
    void testCaseInsensitiveRegex() {
        var case_insensitive_regexp = Parsewisp.parser(
                """
                        S = #'(?i)a+'
                        """);
        Assertions.assertEquals(
                PT.create("S", "aaa"),
                case_insensitive_regexp.parse("aaa"));
        Assertions.assertEquals(
                PT.create("S", "AAA"),
                case_insensitive_regexp.parse("AAA"));
        Assertions.assertEquals(
                PT.create("S", "aAa"),
                case_insensitive_regexp.parse("aAa"));
    }

    @Test
    void testOptionFailureIfEmpty() {
        var opts = ParsingOptions.getDefault().withFailureIfEmpty(true);
        var p = Parsewisp.parser("S = 'a'");
        Assertions.assertTrue(p.parses("b").isEmpty());
        Assertions.assertFalse(p.parses("b", opts).isSuccess());
    }
}