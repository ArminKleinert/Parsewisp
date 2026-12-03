package de.kleinert.parsewisp.tests.typical.grammars;

import de.kleinert.parsewisp.Parsewisp;
import de.kleinert.parsewisp.parser.Parser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.LinkedHashMap;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Test(s) for the Java grammar.
 * <p>
 * Grammar from <a href="https://docs.oracle.com/javase/specs/jls/se21/html/jls-19.html">the Java 21 language specification, section 19</a>.
 */
class TestGrammarJava {
    private @NotNull Parser parser() {
        try {
            return Parsewisp.parser(
                    Files.readString(Path.of("testres/grammars/java21.grammar"))
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void stats() {
        var p = parser();
        var g = p.grammar();
        var stats = g.analyze();
        System.out.println(stats.getUnusedNTs());
    }

    @Test
    void helloWorld() {
        var text = "public class Main { public static void main(String[] args) { System.out.println(\"Hello World!\"); } }";
        Assertions.assertTrue(parser().parse(text).isSuccess());
    }

    @Test
    void basicTestClass() {
        var text = """
                package de.kleinert.parsewisp.parsing;
                
                import de.kleinert.parsewisp.reduction.ReductionType;
                import org.jetbrains.annotations.NotNull;
                
                // Comment
                public abstract sealed class Terminal
                        extends SimpleRule
                        permits EOFTerm, EpsilonTerm, RegexTerm, StringTerm, ValueRangeTerm {
                    /**
                     * Constructor.
                     *
                     * @param hide The hide option.
                     * @param red  The reduction type for this rule.
                     * @since 0.9.7
                     */
                    protected Terminal create(final boolean hide, final @NotNull ReductionType red) {
                    }
                }
                """;
        var res = parser().parse(text);
        Assertions.assertTrue(res.isSuccess());
    }

    @Test
    void biggerTestClass() {
        var text = """
                package de.kleinert.parsewisp.parsing;
                
                import static de.kleinert.parsewisp.trampoline.TrampolineListenerNode.TrampolineListenerKey;
                
                import de.kleinert.parsewisp.collections.FlatResultSeq;
                import de.kleinert.parsewisp.reduction.ReductionType;
                import org.jetbrains.annotations.NotNull;
                
                /**
                 * "Zero or more" repetition. Represents a production which repeatedly ties to match an input. E.g. {@code P*} matches zero or more.
                 * <p>
                 * Notation: {@code {rule}} or {@code rule*}
                 *
                 * @since 0.9.7
                 */
                public final class ZeroOrMoreRule extends RuleWithChild {
                    private ZeroOrMoreRule(final boolean hide,
                                           final @NotNull ReductionType red,
                                           final @NotNull Rule rule) {
                        super(hide, red, rule);
                    }
                
                    /**
                     * Create a new instance. Depending on the implementation, allows for buffering or create a different type of rule.
                     *
                     * @param rule The {@link Rule} to match repeatedly.
                     * @return A rule.
                     * @since 0.9.7
                     */
                    public static @NotNull Rule create(final @NotNull Rule rule) {
                        if (rule instanceof EpsilonTerm)
                            return rule;
                        return new ZeroOrMoreRule(defaultHidden, defaultReductionType, rule);
                    }
                
                    @Override
                    public void parse(final int index, final @NotNull Gll runner) {
                        final @NotNull Rule rule = getRule();
                        final @NotNull TrampolineListenerKey nodeKeyForStar =
                                new TrampolineListenerKey(index, this);
                        runner.pushListener(
                                new TrampolineListenerKey(index, rule),
                                OnceOrMoreRule.plusListener(FlatResultSeq.make(), rule, index, nodeKeyForStar, runner)
                        );
                        runner.pushSuccessMessageWithoutValue(nodeKeyForStar, index);
                    }
                
                    @Override
                    public void fullParse(final int index, final @NotNull Gll runner) {
                        final @NotNull Rule rule = getRule();
                        final @NotNull TrampolineListenerKey nodeKeyForStar =
                                new TrampolineListenerKey(index, this);
                        if (index == runner.tramp().getText().length()) {
                            runner.pushSuccessMessageWithoutValue(nodeKeyForStar, index);
                            return;
                        }
                        runner.pushListener(
                                new TrampolineListenerKey(index, rule),
                                OnceOrMoreRule.plusFullListener(FlatResultSeq.make(), rule, index, nodeKeyForStar, runner));
                    }
                
                    @Override
                    public @NotNull ZeroOrMoreRule withRule(final @NotNull Rule rule) {
                        return new ZeroOrMoreRule(hide, red, rule);
                    }
                
                    @Override
                    public @NotNull ZeroOrMoreRule withHideTag(boolean hide) {
                        return isHiddenInResult() == hide ? this : new ZeroOrMoreRule(hide, red, rule);
                    }
                
                    @Override
                    public @NotNull ZeroOrMoreRule withReduction(@NotNull ReductionType red) {
                        return getReduction() == red ? this : new ZeroOrMoreRule(hide, red, rule);
                    }
                }
                """;
        var res = parser().parse(text);
        Assertions.assertTrue(res.isSuccess());
    }

    @Test
    void testWhichIsAcceptablyBig() {
        var text = """
                package de.kleinert.parsewisp.tests.typical.rules_available;
                class RulesAvailableGeneralizedTests {
                """;
        text += "private static void doNothing(List opts, boolean run) {}".repeat(500);
        text += "}";
        var res = parser().parse(text);
        Assertions.assertTrue(res.isSuccess());
    }

    @Test
    void testWhichIsWayTooBig() {
        var text = """
                package de.kleinert.parsewisp.tests.typical.rules_available;
                class RulesAvailableGeneralizedTests {
                """;
        text += "private static void doNothing(List opts, boolean run) {}".repeat(1000); // Note: Maximum repeat as of 2026.11.21: 3537
        text += "}";
        var res = parser().parse(text);
        Assertions.assertTrue(res.isSuccess());
    }

    @Test
    void testParseParsewispSources() throws IOException {
        BiPredicate<Path, BasicFileAttributes> matcher = (p, bfa) -> bfa.isRegularFile();
        final var files = Stream.concat(
                        Files.find(Paths.get("src"), 999, matcher),
                        Files.find(Paths.get("test"), 999, matcher))
                .filter(p -> p.toString().endsWith(".java"))
                .sorted()
                .toList();
        var p = parser();

        long totalTime = 0;
        long byteCount = 0;
        long lineCount = 0;
        long slocCount = 0;
        long start;
        long end;

        var counts = new LinkedHashMap<String, Long>();

        for (Path file : files) {
            var s = Files.readString(file);
            start = System.nanoTime();
            var res = p.parse(s);
            end = System.nanoTime();
            Assertions.assertTrue(
                    res.isSuccess(),
                    () -> "Failed testcase.\n" + res.castToParseFailure());
            long diffMillis = (end - start) / 1_000_000;
            totalTime += diffMillis;

            var lines = s.lines().count();
            byteCount += s.length();
            lineCount += lines;

            var sloc = s.lines()
                    .map(String::trim)
                    .filter(Predicate.not(l ->
                            l.isBlank() || l.startsWith("*") || l.startsWith("//") || l.startsWith("/*")
                                    || l.startsWith("package") || l.startsWith("import")))
                    .count();
            slocCount += sloc;

            System.out.println("Parsed " + file + " in " + diffMillis + " ms (" + s.length() + " chars; " + lines + " lines; " + sloc + " sloc)");

            var parent = file.toFile().getParent();
            counts.putIfAbsent(parent, 0L);
            counts.computeIfPresent(parent, (ignore, l) -> l + 1L);
        }
        System.out.println("Done. Parsed " + files.size() + " files with a total of " + byteCount + " chars and " + lineCount + " lines (" + slocCount + " sloc). Total time: " + totalTime + " ms");
        System.out.println("Counts: " + counts);
    }
}
/*
Parsed src/de/kleinert/parsewisp/Cfg.java in 743 ms (13150 chars; 285 lines; 231 sloc)
Parsed src/de/kleinert/parsewisp/CfgGrammar.java in 339 ms (6303 chars; 162 lines; 112 sloc)
Parsed src/de/kleinert/parsewisp/Parsewisp.java in 84 ms (4689 chars; 125 lines; 57 sloc)
Parsed src/de/kleinert/parsewisp/Sym.java in 69 ms (2616 chars; 100 lines; 55 sloc)
Parsed src/de/kleinert/parsewisp/collections/FlatResultSeq.java in 149 ms (5895 chars; 164 lines; 54 sloc)
Parsed src/de/kleinert/parsewisp/collections/LazySupplierList.java in 351 ms (8420 chars; 324 lines; 221 sloc)
Parsed src/de/kleinert/parsewisp/collections/PretenderList.java in 71 ms (3194 chars; 131 lines; 94 sloc)
Parsed src/de/kleinert/parsewisp/error/IllegalGrammarException.java in 2 ms (400 chars; 18 lines; 5 sloc)
Parsed src/de/kleinert/parsewisp/error/ParserCreationFailure.java in 7 ms (1376 chars; 46 lines; 11 sloc)
Parsed src/de/kleinert/parsewisp/functions/Listener.java in 2 ms (581 chars; 21 lines; 4 sloc)
Parsed src/de/kleinert/parsewisp/functions/NegativeListener.java in 1 ms (345 chars; 16 lines; 4 sloc)
Parsed src/de/kleinert/parsewisp/functions/Procedure.java in 1 ms (354 chars; 16 lines; 4 sloc)
Parsed src/de/kleinert/parsewisp/grammar/BufferForRules.java in 61 ms (4091 chars; 100 lines; 41 sloc)
Parsed src/de/kleinert/parsewisp/grammar/Grammar.java in 497 ms (13663 chars; 375 lines; 178 sloc)
Parsed src/de/kleinert/parsewisp/grammar/GrammarBuilder.java in 552 ms (26846 chars; 775 lines; 287 sloc)
Parsed src/de/kleinert/parsewisp/grammar/GrammarPrinter.java in 507 ms (21237 chars; 555 lines; 191 sloc)
Parsed src/de/kleinert/parsewisp/parser/Parser.java in 151 ms (7312 chars; 175 lines; 74 sloc)
Parsed src/de/kleinert/parsewisp/parser_options/ParserCreationOptions.java in 153 ms (9299 chars; 247 lines; 101 sloc)
Parsed src/de/kleinert/parsewisp/parser_options/ParsingOptions.java in 108 ms (13449 chars; 301 lines; 58 sloc)
Parsed src/de/kleinert/parsewisp/parser_options/RedefinitionOption.java in 3 ms (1672 chars; 69 lines; 7 sloc)
Parsed src/de/kleinert/parsewisp/parser_options/Unhide.java in 45 ms (3743 chars; 94 lines; 31 sloc)
Parsed src/de/kleinert/parsewisp/parser_options/UnhideOptions.java in 1 ms (833 chars; 42 lines; 6 sloc)
Parsed src/de/kleinert/parsewisp/parsing/AlternationRule.java in 134 ms (4248 chars; 132 lines; 59 sloc)
Parsed src/de/kleinert/parsewisp/parsing/ConcatRule.java in 218 ms (5798 chars; 144 lines; 95 sloc)
Parsed src/de/kleinert/parsewisp/parsing/EOFTerm.java in 53 ms (2003 chars; 74 lines; 40 sloc)
Parsed src/de/kleinert/parsewisp/parsing/EpsilonTerm.java in 64 ms (2318 chars; 68 lines; 37 sloc)
Parsed src/de/kleinert/parsewisp/parsing/ExclusionRule.java in 293 ms (9691 chars; 247 lines; 160 sloc)
Parsed src/de/kleinert/parsewisp/parsing/Gll.java in 832 ms (20485 chars; 485 lines; 347 sloc)
Parsed src/de/kleinert/parsewisp/parsing/LookaheadRule.java in 52 ms (2180 chars; 64 lines; 41 sloc)
Parsed src/de/kleinert/parsewisp/parsing/NegativeLookaheadRule.java in 65 ms (2729 chars; 83 lines; 50 sloc)
Parsed src/de/kleinert/parsewisp/parsing/NonTerminal.java in 175 ms (2911 chars; 88 lines; 52 sloc)
Parsed src/de/kleinert/parsewisp/parsing/OnceOrMoreRule.java in 124 ms (4672 chars; 118 lines; 86 sloc)
Parsed src/de/kleinert/parsewisp/parsing/OptionalRule.java in 106 ms (2341 chars; 67 lines; 43 sloc)
Parsed src/de/kleinert/parsewisp/parsing/OrderedChoiceRule.java in 114 ms (4158 chars; 111 lines; 70 sloc)
Parsed src/de/kleinert/parsewisp/parsing/RegexTerm.java in 229 ms (5307 chars; 148 lines; 76 sloc)
Parsed src/de/kleinert/parsewisp/parsing/Rule.java in 84 ms (5095 chars; 173 lines; 41 sloc)
Parsed src/de/kleinert/parsewisp/parsing/RuleWithChild.java in 80 ms (2268 chars; 72 lines; 35 sloc)
Parsed src/de/kleinert/parsewisp/parsing/RuleWithManyChildren.java in 159 ms (2682 chars; 85 lines; 39 sloc)
Parsed src/de/kleinert/parsewisp/parsing/SimpleRule.java in 4 ms (685 chars; 24 lines; 7 sloc)
Parsed src/de/kleinert/parsewisp/parsing/SpecialSequenceRule.java in 88 ms (4147 chars; 118 lines; 66 sloc)
Parsed src/de/kleinert/parsewisp/parsing/StringTerm.java in 105 ms (4749 chars; 127 lines; 72 sloc)
Parsed src/de/kleinert/parsewisp/parsing/Terminal.java in 7 ms (644 chars; 24 lines; 7 sloc)
Parsed src/de/kleinert/parsewisp/parsing/TransformRule.java in 106 ms (4097 chars; 116 lines; 66 sloc)
Parsed src/de/kleinert/parsewisp/parsing/ValueRangeTerm.java in 273 ms (3517 chars; 113 lines; 68 sloc)
Parsed src/de/kleinert/parsewisp/parsing/VariableRepetitionRule.java in 251 ms (8258 chars; 206 lines; 147 sloc)
Parsed src/de/kleinert/parsewisp/parsing/ZeroOrMoreRule.java in 131 ms (2548 chars; 70 lines; 44 sloc)
Parsed src/de/kleinert/parsewisp/reduction/Reduction.java in 59 ms (7426 chars; 210 lines; 56 sloc)
Parsed src/de/kleinert/parsewisp/result/Node.java in 49 ms (3577 chars; 115 lines; 40 sloc)
Parsed src/de/kleinert/parsewisp/result/ParseFailure.java in 19 ms (1858 chars; 50 lines; 17 sloc)
Parsed src/de/kleinert/parsewisp/result/ParseFailureNode.java in 63 ms (717 chars; 24 lines; 10 sloc)
Parsed src/de/kleinert/parsewisp/result/ParseResult.java in 19 ms (1725 chars; 65 lines; 21 sloc)
Parsed src/de/kleinert/parsewisp/result/ParseTree.java in 522 ms (16086 chars; 483 lines; 265 sloc)
Parsed src/de/kleinert/parsewisp/result/ParsesResult.java in 68 ms (4629 chars; 146 lines; 64 sloc)
Parsed src/de/kleinert/parsewisp/result/TotalParsesFailureNode.java in 8 ms (791 chars; 24 lines; 9 sloc)
Parsed src/de/kleinert/parsewisp/result/failure/FailureUtil.java in 206 ms (5452 chars; 150 lines; 81 sloc)
Parsed src/de/kleinert/parsewisp/result/failure/ParseFailureReason.java in 44 ms (2964 chars; 67 lines; 27 sloc)
Parsed src/de/kleinert/parsewisp/result/success/ParseMessage.java in 97 ms (5101 chars; 155 lines; 51 sloc)
Parsed src/de/kleinert/parsewisp/trampoline/ListenerKey.java in 1 ms (432 chars; 14 lines; 2 sloc)
Parsed src/de/kleinert/parsewisp/trampoline/ListenerNode.java in 7 ms (1119 chars; 28 lines; 8 sloc)
Parsed src/de/kleinert/parsewisp/trampoline/MsgCacheKey.java in 1 ms (339 chars; 14 lines; 2 sloc)
Parsed src/de/kleinert/parsewisp/trampoline/Tramp.java in 212 ms (8331 chars; 290 lines; 114 sloc)
Parsed src/de/kleinert/parsewisp/util/StrParser.java in 180 ms (5060 chars; 129 lines; 73 sloc)
Parsed src/de/kleinert/parsewisp/util/Transform.java in 133 ms (6981 chars; 166 lines; 55 sloc)
Parsed src/de/kleinert/parsewisp/viz/Viztool.java in 151 ms (4114 chars; 103 lines; 52 sloc)
Parsed test/de/kleinert/parsewisp/tests/Arithmetic.java in 425 ms (9405 chars; 244 lines; 133 sloc)
Parsed test/de/kleinert/parsewisp/tests/LLTest.java in 75 ms (3440 chars; 120 lines; 94 sloc)
Parsed test/de/kleinert/parsewisp/tests/NewFeaturesTest.java in 547 ms (10564 chars; 282 lines; 239 sloc)
Parsed test/de/kleinert/parsewisp/tests/PerformanceTests.java in 34 ms (8179 chars; 117 lines; 19 sloc)
Parsed test/de/kleinert/parsewisp/tests/obnoxious_tests/ObnoxiousTestCase.java in 25 ms (1961 chars; 63 lines; 22 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/CharRangeTest.java in 306 ms (5539 chars; 108 lines; 89 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ConvTest.java in 105 ms (3716 chars; 100 lines; 63 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/CornerCasesTests.java in 52 ms (2316 chars; 52 lines; 33 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/EofTest.java in 27 ms (1284 chars; 40 lines; 25 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ExclusionTest.java in 343 ms (4775 chars; 116 lines; 80 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/FlatResultSeqTest.java in 44 ms (1505 chars; 34 lines; 28 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/GrammarBuilderTest.java in 294 ms (6754 chars; 136 lines; 108 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/GrammarPrinterTest.java in 327 ms (5254 chars; 171 lines; 152 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/GrammarTest.java in 292 ms (4914 chars; 129 lines; 105 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/IdentifierNamesTest.java in 20 ms (794 chars; 18 lines; 11 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/IterativeRegexTest.java in 101 ms (2919 chars; 85 lines; 63 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/LazySupplierListTest.java in 47 ms (1835 chars; 51 lines; 29 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/MultipleLookaheadsTest.java in 97 ms (2356 chars; 62 lines; 43 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/OrderedChoiceRuleTest.java in 21 ms (1037 chars; 35 lines; 23 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ParseTreeSpanTest.java in 74 ms (2510 chars; 71 lines; 53 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ParserAsFunctionTest.java in 42 ms (1580 chars; 43 lines; 28 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ParsewispCoreTest.java in 2252 ms (34690 chars; 945 lines; 810 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ParsewispParserCreationTest.java in 167 ms (3989 chars; 112 lines; 83 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ParsewispTest.java in 1512 ms (22653 chars; 550 lines; 469 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/ReductionTest.java in 230 ms (5927 chars; 133 lines; 50 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/RuleExamplesTests.java in 28 ms (1171 chars; 30 lines; 20 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/StrParserTest.java in 25 ms (1106 chars; 43 lines; 31 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/StrangeNonTerminalNamesTest.java in 27 ms (1247 chars; 37 lines; 24 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/StringTest.java in 20 ms (1045 chars; 30 lines; 21 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/TestVariableRepetitionFailures.java in 264 ms (4309 chars; 103 lines; 77 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/TransformTest.java in 144 ms (3905 chars; 107 lines; 87 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/UnhideOptionsTest.java in 27 ms (1327 chars; 36 lines; 23 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/VariableRepetitionTest.java in 375 ms (6646 chars; 152 lines; 119 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/collections/FlatResultSeqTest.java in 106 ms (2234 chars; 70 lines; 48 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarBF.java in 60 ms (2715 chars; 68 lines; 48 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarC99Scannerless.java in 46 ms (1336 chars; 42 lines; 21 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarClojure.java in 240 ms (6343 chars; 154 lines; 100 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarEdn.java in 578 ms (11591 chars; 300 lines; 258 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarJava.java in 355 ms (9811 chars; 236 lines; 156 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarLyra.java in 12 ms (1052 chars; 35 lines; 16 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarOTC.java in 16 ms (1192 chars; 36 lines; 17 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarPlastic.java in 242 ms (9206 chars; 296 lines; 229 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarPoetic.java in 213 ms (4616 chars; 126 lines; 81 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarSASL.java in 82 ms (4051 chars; 105 lines; 81 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/grammars/TestGrammarYail.java in 41 ms (1867 chars; 62 lines; 41 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/AlternationRuleTest.java in 1115 ms (24397 chars; 499 lines; 400 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/ConcatRuleTest.java in 869 ms (18155 chars; 377 lines; 277 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/EOFTermTest.java in 343 ms (6609 chars; 155 lines; 106 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/EpsilonTermTest.java in 268 ms (6488 chars; 152 lines; 103 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/ExclusionRuleTest.java in 634 ms (11048 chars; 282 lines; 205 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/LookaheadRuleTest.java in 589 ms (11265 chars; 277 lines; 207 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/NegativeLookaheadRuleTest.java in 578 ms (10674 chars; 261 lines; 193 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/NonTerminalTest.java in 315 ms (7508 chars; 192 lines; 146 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/OnceOrMoreRuleTest.java in 434 ms (9317 chars; 231 lines; 159 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/OptionalRuleTest.java in 519 ms (10035 chars; 240 lines; 167 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/OrderedChoiceRuleTest.java in 1003 ms (17495 chars; 361 lines; 269 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/RegexTermTest.java in 448 ms (8546 chars; 215 lines; 158 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/SpecialSequenceRuleTest.java in 253 ms (7464 chars; 189 lines; 132 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/StringTermTest.java in 634 ms (12238 chars; 291 lines; 217 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/TransformRuleTest.java in 372 ms (8578 chars; 227 lines; 160 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/ValueRangeTermTest.java in 427 ms (8617 chars; 207 lines; 137 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/VariableRepetitionRuleTest.java in 628 ms (11949 chars; 284 lines; 202 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/parsing/ZeroOrMoreRuleTest.java in 571 ms (10056 chars; 242 lines; 168 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/redefinition_options/RedefinitionOptionTest.java in 56 ms (2643 chars; 65 lines; 47 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/rules_available/RuleAlternativesTests.java in 150 ms (3138 chars; 84 lines; 67 sloc)
Parsed test/de/kleinert/parsewisp/tests/typical/rules_available/RulesAvailableDefaultTest.java in 391 ms (8297 chars; 203 lines; 157 sloc)
Parsed test/de/kleinert/parsewisp/testutil/Gr.java in 53 ms (1754 chars; 57 lines; 31 sloc)
Parsed test/de/kleinert/parsewisp/testutil/PT.java in 18 ms (2586 chars; 66 lines; 16 sloc)
Parsed test/de/kleinert/parsewisp/testutil/TimeUtil.java in 91 ms (3135 chars; 90 lines; 48 sloc)
Done. Parsed 133 files with a total of 782359 chars and 20463 lines (12643 sloc). Total time: 30602 ms
 */