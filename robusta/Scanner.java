package robusta;

import java.io.*;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class Scanner implements Iterator<Token> {

    private BufferedReader input;   // buffered reader to read file
    private boolean closed; // flag for whether reader is closed or not

    private int lineNum;    // current line number
    private int charPos;    // character offset on current line
    private int startLine;
    private int startPos;

    private int nextChar;   // contains the next char (-1 == EOF)

    private final String sourceFileName;

    // reader will be a FileReader over the source file
    public Scanner (String sourceFileName, Reader reader) {
        // System.out.println("Input: "+sourceFileName);
        this.sourceFileName = sourceFileName;
        input = new BufferedReader(reader);
    
        closed = false;
        lineNum = 1;
        charPos = 1;

        try {
            nextChar = input.read();
        } catch(IOException e) {
            e.printStackTrace();
        }
    }

    // signal an error message
    public void Error (String msg, Exception e) {
        System.err.println("Scanner: Line - " + lineNum + ", Char - " + charPos);
        if (e != null) {
            e.printStackTrace();
        }
        System.err.println(msg);
    }

    /*
     * helper function for reading a single char from input
     * can be used to catch and handle any IOExceptions,
     * advance the charPos or lineNum, etc.
     */
    private int readChar () {
        int c = nextChar;
        //nextChar not EOF -> load new nextChar
        if (c != -1) {
            try {
                nextChar = input.read();
            } catch (IOException e) {
                e.printStackTrace();
            }
            if (c == '\n') {
                charPos = 1;
                lineNum++;
            } else {
                charPos++;
            }
        }
        return c;
    }

    /*
     * function to query whether or not more characters can be read
     * depends on closed and nextChar
     */
    @Override
    public boolean hasNext () {
        return !closed;
    }

    /*
     *	returns next Token from input
     *
     *  invariants:
     *  1. call assumes that nextChar is already holding an unread character
     *  2. return leaves nextChar containing an untokenized character
     *  3. closes reader when emitting EOF
     */
    @Override
    public Token next () {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }

        // skip whitespace so spaces/newlines are not tokens
        while (nextChar != -1 && Character.isWhitespace(nextChar)) {
            readChar();
        }

        // emit EOF once, then close so hasNext() becomes false
        if (nextChar == -1) {
            closed = true;
            try {
                input.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            return Token.EOF(lineNum, charPos);
        }

        // location is the beginning of the token
        startLine = lineNum;
        startPos = charPos;

        Character c = (char) nextChar;
        readChar();

        // scan word
        if (Character.isLetter(c)) {
            return scanWord(c);
        }

        // scan number (no whitespace between '-' and first digit)
        if (Character.isDigit(c) || (c == '-' && Character.isDigit(nextChar))) {
            return scanNumber(c);
        }

        // single symbols ,:;.()[]{}
        if (c == ',' || c == ':' || c == ';' || c == '.' || c == '(' || c == ')' || c == '[' || c == ']' || c == '{' || c == '}') {
            return new Token(c.toString(), startLine, startPos);
        }

        // comment - single line
        if (c == '/' && nextChar == '/') {
            readChar();
            scanComment();
            return next();
        }

        // comment - multi line
        if (c == '/' && nextChar == '*') {
            readChar();
            boolean commentClosed = scanCommentMultiLine();

            if (!commentClosed) {
                return Token.ERROR("/*", startLine, startPos);
            }

            return next();
        }

        // symbol
        if (c == '^' || c == '*' || c == '/' || c == '%' || c == '+' || c == '-' || c == '=' || c == '<' || c == '>' || c == '!') {
            return scanSymbol(c);
        }

        return scanError(c.toString());
    }
    
    
    // OPTIONAL: add any additional helper or convenience methods
    //           that you find make for a cleaner design
    //           (useful for handling special case Tokens such as comments, id, numbers, etc.)

    private Token scanWord (Character start) {
        // create word builder
        StringBuilder word = new StringBuilder();
        word.append(start);

        // loop until end of word
        while (hasNext() && (Character.isLetter(nextChar) || Character.isDigit(nextChar) || nextChar == '_')) {
            word.append((char) nextChar);
            readChar();
        }
        
        // match word
        String wordStr = word.toString();
        if (Token.Kind.matches(wordStr)) {
            return new Token(wordStr, startLine, startPos);
        }

        // if word is not matched to a keyword, return IDENT
        return Token.IDENT(wordStr, startLine, startPos);
    }

    private Token scanNumber (Character start) {
        // create number builder
        StringBuilder number = new StringBuilder();
        number.append(start);

        // loop until end of number
        while (hasNext() && Character.isDigit(nextChar)) {
            number.append((char) nextChar);
            readChar();
        }

        // return integer
        if (!hasNext() || nextChar != '.') {
            return Token.INT_VAL(number.toString(), startLine, startPos);
        }

        // scan float
        number.append('.');
        readChar();

        if (!hasNext() || !Character.isDigit(nextChar)) {
            // 12. is not a valid float; extra stray chars glue onto the ERROR lexeme
            return scanError(number.toString());
        }

        // loop until end of float
        while (hasNext() && Character.isDigit(nextChar)) {
            number.append((char) nextChar);
            readChar();
        }
        
        // return float — keep the source lexeme (avoid Float.toString rounding)
        return Token.FLOAT_VAL(number.toString(), startLine, startPos);
    }

    private void scanComment () {
        while (nextChar != -1 && nextChar != '\n') {
            readChar();
        }
    }

    private boolean scanCommentMultiLine () {
        while (nextChar != -1) {
            int c = readChar();
            if (c == '*' && nextChar == '/') {
                readChar();
                return true;
            }
        }
        return false;
    }

    private Token scanSymbol (Character c) {
        // ! must be followed by =
        if (c == '!' && nextChar != '=') {
            return scanError(c.toString());
        }

        if (nextChar == '=') {
            readChar();
            return new Token(c.toString() + '=', startLine, startPos);
        }

        if (c == '+' && nextChar == '+') {
            readChar();
            return new Token(c.toString() + '+', startLine, startPos);
        }

        if (c == '-' && nextChar == '-') {
            readChar();
            return new Token(c.toString() + '-', startLine, startPos);
        }

        return new Token(c.toString(), startLine, startPos);
    }

    public String sourceFileName () {
        return sourceFileName;
    }

    private Token scanError(String soFar) {
        StringBuilder err = new StringBuilder(soFar);
        while (nextChar != -1
                && !Character.isWhitespace(nextChar)
                && !canStartToken(nextChar)) {
            err.append((char) nextChar);
            readChar();
        }
        return Token.ERROR(err.toString(), startLine, startPos);
    }

    private boolean canStartToken(int c) {
        return Character.isLetter(c) || Character.isDigit(c) || c == '.' || c == '-' || c == '+' || c == '*' || c == '/' || c == '%' || c == '=' || c == '<' || c == '>' || c == '!' || c == '^' || c == ':' || c == ';' || c == ',' || c == '(' || c == ')' || c == '[' || c == ']' || c == '{' || c == '}';
    }
}
