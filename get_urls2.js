const https = require('http'); // gwfh is http sometimes, wait, both

const url = 'https://gwfh.mranftl.com/api/fonts/josefin-sans?subsets=latin';

https.get(url, (res) => {
  let data = '';
  res.on('data', chunk => data += chunk);
  res.on('end', () => console.log(data));
});
