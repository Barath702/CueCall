const https = require('https');

const url = 'https://gwfh.mranftl.com/api/fonts/josefin-sans?subsets=latin';

https.get(url, (res) => {
  let data = '';
  res.on('data', chunk => data += chunk);
  res.on('end', () => console.log(data));
});
