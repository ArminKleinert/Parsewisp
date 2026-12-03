package de.kleinert.parsewisp;

import de.kleinert.parsewisp.error.*;
import de.kleinert.parsewisp.grammar.*;
import de.kleinert.parsewisp.parser.Parser;
import de.kleinert.parsewisp.parser_options.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The main interface for interacting with the library.
 *
 * @since 0.9.7
 */
public final class Parsewisp {
    private Parsewisp() {
    }

    /**
     * Creates a parser from a grammar specification, using the default creation options.
     *
     * @param grammar The grammar as a string.
     * @return The parser.
     * @see #parser(String, ParserCreationOptions)
     * @see ParserCreationOptions#getDefault()
     * @since 0.9.7
     */
    public static @NotNull Parser parser(final @NotNull String grammar) {
        return parser(grammar, ParserCreationOptions.getDefault());
    }

    /**
     * Creates a parser from a grammar specification. For documentation of the options, see {@link ParserCreationOptions}.
     *
     * @param grammar The grammar as a string.
     * @param options The options.
     * @return The parser.
     * @since 0.9.7
     */
    public static @NotNull Parser parser(final @NotNull String grammar,
                                         final @NotNull ParserCreationOptions options) {
        var grammarForParsingGrammars = CfgGrammar.makeCfg();
        var g = Cfg.make(options).buildGrammar(grammar, grammarForParsingGrammars);
        return parser(g, options);
    }

    /**
     * Equivalent to {@link #parser(Grammar, ParserCreationOptions)}, using {@link ParserCreationOptions#getDefault()} for the options.
     *
     * @param grammar The grammar.
     * @return The parser.
     * @since 0.9.7
     */
    public static @NotNull Parser parser(final @NotNull Grammar grammar) {
        return parser(grammar, ParserCreationOptions.getDefault());
    }

    /**
     * Creates a parser from a grammar. See {@link #parser(String, ParserCreationOptions)} for what the options do.
     *
     * @param grammar The grammar.
     * @param options The options, most importantly the start production.
     * @return The parser.
     * @throws ParserCreationFailure If the start production is invalid.
     * @since 0.9.7
     */
    public static @NotNull Parser parser(@NotNull Grammar grammar,
                                         @Nullable ParserCreationOptions options) {
        if (options == null)
            options = ParserCreationOptions.getDefault();

        if (options.getStartProduction() != null && !grammar.containsKey(options.getStartProduction()))
            throw new ParserCreationFailure("The start production " + options.getStartProduction() + " is not in the grammar.");

        try {
            Grammar g;
            if (options.getStartProduction() == null && !options.doCheckCorrectness() && options.getWhitespaceParser() == null) {
                g = grammar;
            } else {
                var builder = new GrammarBuilder() {
                    @Override
                    protected void make() {
                        addAllProductions(grammar.entrySet());
                    }
                };

                g = builder.buildWithWhitespace(
                        options.getStartProduction(),
                        options.getWhitespaceParser(),
                        options.doCheckCorrectness());
            }

            return new Parser(g, g.getStartSym(), options.getPrinter());
        } catch (IllegalGrammarException exception) {
            throw new ParserCreationFailure(exception);
        }
    }
}
