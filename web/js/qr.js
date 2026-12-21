(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.KBillQR = factory();
  }
}(typeof self !== 'undefined' ? self : this, function () {
  // Pure-JS ISO/IEC 18004 Byte-mode QR Code Generator (Versions 1-10, EC Levels M & L)

  const EXP = new Uint8Array(512);
  const LOG = new Uint8Array(256);
  (function initGF() {
    let x = 1;
    for (let i = 0; i < 255; i++) {
      EXP[i] = x;
      LOG[x] = i;
      x <<= 1;
      if (x & 0x100) x ^= 0x11d;
    }
    for (let i = 255; i < 512; i++) {
      EXP[i] = EXP[i - 255];
    }
  })();

  function gfMul(a, b) {
    if (a === 0 || b === 0) return 0;
    return EXP[LOG[a] + LOG[b]];
  }

  function rsGenerator(ecCount) {
    let poly = [1];
    for (let i = 0; i < ecCount; i++) {
      const next = new Array(poly.length + 1).fill(0);
      const factor = EXP[i];
      for (let j = 0; j < poly.length; j++) {
        next[j] ^= poly[j];
        next[j + 1] ^= gfMul(poly[j], factor);
      }
      poly = next;
    }
    return poly;
  }

  function rsEncode(data, ecCount) {
    const gen = rsGenerator(ecCount);
    const res = new Uint8Array(data.length + ecCount);
    res.set(data);
    for (let i = 0; i < data.length; i++) {
      const coef = res[i];
      if (coef !== 0) {
        for (let j = 0; j < gen.length; j++) {
          res[i + j] ^= gfMul(gen[j], coef);
        }
      }
    }
    return res.slice(data.length);
  }

  const ALIGN_POS = {
    1: [],
    2: [6, 18],
    3: [6, 22],
    4: [6, 26],
    5: [6, 30],
    6: [6, 34],
    7: [6, 22, 38],
    8: [6, 24, 42],
    9: [6, 26, 46],
    10: [6, 28, 50]
  };

  const REMAINDER_BITS = {
    1: 0, 2: 7, 3: 7, 4: 7, 5: 7, 6: 7, 7: 0, 8: 0, 9: 0, 10: 0
  };

  // ISO/IEC 18004 Table 9: [ecBytesPerBlock, blockDataLengths]
  const EC_TABLE = {
    M: {
      ecBits: 0b00,
      versions: {
        1: [10, [16]],
        2: [16, [28]],
        3: [26, [44]],
        4: [18, [32, 32]],
        5: [24, [43, 43]],
        6: [16, [27, 27, 27, 27]],
        7: [18, [31, 31, 31, 31]],
        8: [22, [38, 38, 39, 39]],
        9: [22, [36, 36, 36, 37, 37]],
        10: [26, [43, 43, 43, 43, 44]]
      }
    },
    L: {
      ecBits: 0b01,
      versions: {
        1: [7, [19]],
        2: [10, [34]],
        3: [15, [55]],
        4: [20, [80]],
        5: [26, [108]],
        6: [18, [68, 68]],
        7: [20, [78, 78]],
        8: [24, [97, 97]],
        9: [30, [116, 116]],
        10: [18, [68, 68, 69, 69]]
      }
    }
  };

  function utf8Bytes(str) {
    if (typeof TextEncoder !== 'undefined') {
      return Array.from(new TextEncoder().encode(str));
    }
    const out = [];
    for (let i = 0; i < str.length; i++) {
      let c = str.charCodeAt(i);
      if (c < 0x80) {
        out.push(c);
      } else if (c < 0x800) {
        out.push(0xc0 | (c >> 6), 0x80 | (c & 0x3f));
      } else if (c >= 0xd800 && c <= 0xdbff && i + 1 < str.length) {
        const c2 = str.charCodeAt(++i);
        const cp = 0x10000 + ((c - 0xd800) << 10) + (c2 - 0xdc00);
        out.push(
          0xf0 | (cp >> 18),
          0x80 | ((cp >> 12) & 0x3f),
          0x80 | ((cp >> 6) & 0x3f),
          0x80 | (cp & 0x3f)
        );
      } else {
        out.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 0x3f), 0x80 | (c & 0x3f));
      }
    }
    return out;
  }

  function chooseVersion(byteLen, ecLevel) {
    const levels = ecLevel ? [ecLevel] : ['M', 'L'];
    for (const lvl of levels) {
      const cfg = EC_TABLE[lvl];
      if (!cfg) continue;
      for (let v = 1; v <= 10; v++) {
        const [, blocks] = cfg.versions[v];
        const totalDataBytes = blocks.reduce((a, b) => a + b, 0);
        const countBits = v <= 9 ? 8 : 16;
        const headerBits = 4 + countBits;
        const capBytes = Math.floor((totalDataBytes * 8 - headerBits) / 8);
        if (byteLen <= capBytes) {
          return { version: v, ecLevel: lvl };
        }
      }
    }
    throw new Error('QR payload exceeds Version 10 capacity');
  }

  function encodeDataBits(bytes, version, totalDataBytes) {
    const bits = [];
    function pushBits(val, len) {
      for (let i = len - 1; i >= 0; i--) {
        bits.push((val >> i) & 1);
      }
    }

    // Mode 0100 (Byte)
    pushBits(0b0100, 4);
    pushBits(bytes.length, version <= 9 ? 8 : 16);
    for (const b of bytes) pushBits(b, 8);

    const maxBits = totalDataBytes * 8;
    const termLen = Math.min(4, maxBits - bits.length);
    pushBits(0, termLen);
    while (bits.length % 8 !== 0) bits.push(0);

    const padBytes = [0xec, 0x11];
    let padIdx = 0;
    while (bits.length < maxBits) {
      pushBits(padBytes[padIdx % 2], 8);
      padIdx++;
    }

    const codewords = new Uint8Array(totalDataBytes);
    for (let i = 0; i < totalDataBytes; i++) {
      let byte = 0;
      for (let b = 0; b < 8; b++) {
        byte = (byte << 1) | bits[i * 8 + b];
      }
      codewords[i] = byte;
    }
    return codewords;
  }

  function interleaveBlocks(codewords, ecPerBlock, blockLengths, remainderBits) {
    const dataBlocks = [];
    const ecBlocks = [];
    let offset = 0;
    for (const len of blockLengths) {
      const slice = codewords.slice(offset, offset + len);
      offset += len;
      dataBlocks.push(slice);
      ecBlocks.push(rsEncode(slice, ecPerBlock));
    }

    const outBits = [];
    const maxDataLen = Math.max(...blockLengths);
    for (let i = 0; i < maxDataLen; i++) {
      for (const blk of dataBlocks) {
        if (i < blk.length) {
          for (let b = 7; b >= 0; b--) outBits.push((blk[i] >> b) & 1);
        }
      }
    }
    for (let i = 0; i < ecPerBlock; i++) {
      for (const blk of ecBlocks) {
        for (let b = 7; b >= 0; b--) outBits.push((blk[i] >> b) & 1);
      }
    }
    for (let i = 0; i < remainderBits; i++) outBits.push(0);
    return outBits;
  }

  function formatBits(ecBits, maskId) {
    const data = (ecBits << 3) | maskId;
    let rem = data << 10;
    for (let i = 14; i >= 10; i--) {
      if ((rem >> i) & 1) rem ^= (0x537 << (i - 10));
    }
    return ((data << 10) | rem) ^ 0x5412;
  }

  function versionBits(version) {
    let rem = version << 12;
    for (let i = 17; i >= 12; i--) {
      if ((rem >> i) & 1) rem ^= (0x1f25 << (i - 12));
    }
    return (version << 12) | rem;
  }

  function buildBaseMatrix(version) {
    const n = version * 4 + 17;
    const grid = Array.from({ length: n }, () => new Int8Array(n));
    const isFn = Array.from({ length: n }, () => new Uint8Array(n));

    function setFn(r, c, val) {
      if (r < 0 || r >= n || c < 0 || c >= n) return;
      grid[r][c] = val;
      isFn[r][c] = 1;
    }

    function drawFinder(r0, c0) {
      for (let r = -1; r <= 7; r++) {
        for (let c = -1; c <= 7; c++) {
          const rr = r0 + r;
          const cc = c0 + c;
          if (rr < 0 || rr >= n || cc < 0 || cc >= n) continue;
          const in7 = r >= 0 && r <= 6 && c >= 0 && c <= 6;
          const border = in7 && (r === 0 || r === 6 || c === 0 || c === 6);
          const inner = in7 && r >= 2 && r <= 4 && c >= 2 && c <= 4;
          setFn(rr, cc, border || inner ? 1 : 0);
        }
      }
    }

    drawFinder(0, 0);
    drawFinder(0, n - 7);
    drawFinder(n - 7, 0);

    // Alignment patterns
    const centers = ALIGN_POS[version] || [];
    for (const cr of centers) {
      for (const cc of centers) {
        if (isFn[cr][cc]) continue;
        for (let r = -2; r <= 2; r++) {
          for (let c = -2; c <= 2; c++) {
            const dark = Math.max(Math.abs(r), Math.abs(c)) !== 1;
            setFn(cr + r, cc + c, dark ? 1 : 0);
          }
        }
      }
    }

    // Timing patterns
    for (let i = 8; i < n - 8; i++) {
      const bit = i % 2 === 0 ? 1 : 0;
      if (!isFn[6][i]) setFn(6, i, bit);
      if (!isFn[i][6]) setFn(i, 6, bit);
    }

    // Dark module
    setFn(n - 8, 8, 1);

    // Reserve format info areas
    for (let i = 0; i <= 8; i++) {
      if (!isFn[8][i]) setFn(8, i, 0);
      if (!isFn[i][8]) setFn(i, 8, 0);
    }
    for (let i = 0; i < 8; i++) {
      setFn(8, n - 1 - i, 0);
      if (i < 7) setFn(n - 1 - i, 8, 0);
    }

    // Version info for V >= 7
    if (version >= 7) {
      const vBits = versionBits(version);
      for (let i = 0; i < 18; i++) {
        const bit = (vBits >> i) & 1;
        const a = Math.floor(i / 3);
        const b = i % 3;
        setFn(a, n - 11 + b, bit);
        setFn(n - 11 + b, a, bit);
      }
    }

    return { n, grid, isFn };
  }

  function placeDataBits(grid, isFn, n, bitStream) {
    let idx = 0;
    let upward = true;
    for (let right = n - 1; right >= 1; right -= 2) {
      if (right === 6) right = 5;
      for (let step = 0; step < n; step++) {
        const r = upward ? n - 1 - step : step;
        for (let dx = 0; dx < 2; dx++) {
          const c = right - dx;
          if (!isFn[r][c]) {
            grid[r][c] = idx < bitStream.length ? bitStream[idx++] : 0;
          }
        }
      }
      upward = !upward;
    }
  }

  function maskBit(maskId, r, c) {
    switch (maskId) {
      case 0: return (r + c) % 2 === 0;
      case 1: return r % 2 === 0;
      case 2: return c % 3 === 0;
      case 3: return (r + c) % 3 === 0;
      case 4: return (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0;
      case 5: return ((r * c) % 2 + (r * c) % 3) === 0;
      case 6: return (((r * c) % 2 + (r * c) % 3) % 2) === 0;
      case 7: return (((r + c) % 2 + (r * c) % 3) % 2) === 0;
      default: return false;
    }
  }

  function writeFormatInfo(grid, n, ecBits, maskId) {
    const fBits = formatBits(ecBits, maskId);
    // Copy 1: around top-left
    const coords1 = [
      [8, 0], [8, 1], [8, 2], [8, 3], [8, 4], [8, 5], [8, 7], [8, 8],
      [7, 8], [5, 8], [4, 8], [3, 8], [2, 8], [1, 8], [0, 8]
    ];
    // Copy 2: bottom-left & top-right
    const coords2 = [
      [n - 1, 8], [n - 2, 8], [n - 3, 8], [n - 4, 8], [n - 5, 8], [n - 6, 8], [n - 7, 8],
      [8, n - 8], [8, n - 7], [8, n - 6], [8, n - 5], [8, n - 4], [8, n - 3], [8, n - 2], [8, n - 1]
    ];
    for (let i = 0; i < 15; i++) {
      const bit = (fBits >> (14 - i)) & 1;
      grid[coords1[i][0]][coords1[i][1]] = bit;
      grid[coords2[i][0]][coords2[i][1]] = bit;
    }
  }

  function penaltyScore(grid, n) {
    let score = 0;

    // N1: 5+ consecutive same-colored modules in row/col
    for (let r = 0; r < n; r++) {
      let runColor = grid[r][0], runLen = 1;
      for (let c = 1; c < n; c++) {
        if (grid[r][c] === runColor) {
          runLen++;
        } else {
          if (runLen >= 5) score += 3 + (runLen - 5);
          runColor = grid[r][c];
          runLen = 1;
        }
      }
      if (runLen >= 5) score += 3 + (runLen - 5);
    }
    for (let c = 0; c < n; c++) {
      let runColor = grid[0][c], runLen = 1;
      for (let r = 1; r < n; r++) {
        if (grid[r][c] === runColor) {
          runLen++;
        } else {
          if (runLen >= 5) score += 3 + (runLen - 5);
          runColor = grid[r][c];
          runLen = 1;
        }
      }
      if (runLen >= 5) score += 3 + (runLen - 5);
    }

    // N2: 2x2 blocks of same color
    for (let r = 0; r < n - 1; r++) {
      for (let c = 0; c < n - 1; c++) {
        const v = grid[r][c];
        if (grid[r][c + 1] === v && grid[r + 1][c] === v && grid[r + 1][c + 1] === v) {
          score += 3;
        }
      }
    }

    // N3: 1011101 with 4 light modules before or after
    function checkLineN3(getBit) {
      let count = 0;
      for (let i = 0; i <= n - 11; i++) {
        const p1 = getBit(i) === 1 && getBit(i + 1) === 0 && getBit(i + 2) === 1 &&
                   getBit(i + 3) === 1 && getBit(i + 4) === 1 && getBit(i + 5) === 0 &&
                   getBit(i + 6) === 1 && getBit(i + 7) === 0 && getBit(i + 8) === 0 &&
                   getBit(i + 9) === 0 && getBit(i + 10) === 0;
        const p2 = getBit(i) === 0 && getBit(i + 1) === 0 && getBit(i + 2) === 0 &&
                   getBit(i + 3) === 0 && getBit(i + 4) === 1 && getBit(i + 5) === 0 &&
                   getBit(i + 6) === 1 && getBit(i + 7) === 1 && getBit(i + 8) === 1 &&
                   getBit(i + 9) === 0 && getBit(i + 10) === 1;
        if (p1 || p2) count++;
      }
      return count * 40;
    }
    for (let r = 0; r < n; r++) score += checkLineN3(c => grid[r][c]);
    for (let c = 0; c < n; c++) score += checkLineN3(r => grid[r][c]);

    // N4: dark module ratio
    let dark = 0;
    for (let r = 0; r < n; r++) {
      for (let c = 0; c < n; c++) dark += grid[r][c];
    }
    const pct = (dark * 100) / (n * n);
    const prev5 = Math.abs(Math.floor(pct / 5) * 5 - 50) / 5;
    const next5 = Math.abs(Math.ceil(pct / 5) * 5 - 50) / 5;
    score += Math.min(prev5, next5) * 10;

    return score;
  }

  function encodeMatrix(text, ecLevel) {
    const str = String(text || 'K-BILL');
    const bytes = utf8Bytes(str);
    const chosen = chooseVersion(bytes.length, ecLevel);
    const cfg = EC_TABLE[chosen.ecLevel];
    const [ecPerBlock, blockLengths] = cfg.versions[chosen.version];
    const totalDataBytes = blockLengths.reduce((a, b) => a + b, 0);

    const codewords = encodeDataBits(bytes, chosen.version, totalDataBytes);
    const bitStream = interleaveBlocks(
      codewords,
      ecPerBlock,
      blockLengths,
      REMAINDER_BITS[chosen.version]
    );

    const { n, grid: baseGrid, isFn } = buildBaseMatrix(chosen.version);
    placeDataBits(baseGrid, isFn, n, bitStream);

    let bestMask = 0;
    let bestScore = Infinity;
    let bestGrid = null;

    for (let mask = 0; mask < 8; mask++) {
      const candidate = baseGrid.map(row => new Int8Array(row));
      for (let r = 0; r < n; r++) {
        for (let c = 0; c < n; c++) {
          if (!isFn[r][c] && maskBit(mask, r, c)) {
            candidate[r][c] ^= 1;
          }
        }
      }
      writeFormatInfo(candidate, n, cfg.ecBits, mask);
      const s = penaltyScore(candidate, n);
      if (s < bestScore) {
        bestScore = s;
        bestMask = mask;
        bestGrid = candidate;
      }
    }

    return {
      version: chosen.version,
      ecLevel: chosen.ecLevel,
      mask: bestMask,
      size: n,
      matrix: bestGrid.map(row => Array.from(row))
    };
  }

  function generateSvg(text, size = 140, ecLevel) {
    const qr = encodeMatrix(text, ecLevel);
    const n = qr.size;
    const quiet = 4;
    const total = n + quiet * 2;
    let paths = '';
    for (let r = 0; r < n; r++) {
      for (let c = 0; c < n; c++) {
        if (qr.matrix[r][c]) {
          paths += `<rect x="${c + quiet}" y="${r + quiet}" width="1" height="1" fill="#111827"/>`;
        }
      }
    }
    return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${total} ${total}" shape-rendering="crispEdges" style="background:#ffffff;border-radius:8px"><rect width="${total}" height="${total}" fill="#ffffff"/>${paths}</svg>`;
  }

  return {
    encodeMatrix,
    generateSvg,
    _internal: { rsEncode, formatBits, versionBits }
  };
}));
